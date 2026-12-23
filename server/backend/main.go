package main

import (
	"crypto/subtle"
	"database/sql"
	"encoding/json"
	"errors"
	"log"
	"net/http"
	"os"
	"strings"
	"time"

	_ "github.com/lib/pq"
)

type ServerNode struct {
	ID                       string `json:"id"`
	Name                     string `json:"name"`
	CountryCode              string `json:"country_code"`
	City                     string `json:"city"`
	Host                     string `json:"host"`
	Port                     int    `json:"port"`
	Protocol                 string `json:"protocol"`
	ShareURI                 string `json:"share_uri"`
	ExpectedStaticIP         string `json:"expected_static_ip"`
	ProviderName             string `json:"provider_name"`
	StaticVerifiedByProvider bool   `json:"static_verified_by_provider"`
	CreatedAt                string `json:"created_at"`
}

type App struct {
	db         *sql.DB
	adminToken string
	httpClient *http.Client
}

func main() {
	port := envOrDefault("PORT", "8080")
	dsn := os.Getenv("DATABASE_URL")
	adminToken := os.Getenv("ADMIN_API_TOKEN")
	if dsn == "" || adminToken == "" {
		log.Fatal("DATABASE_URL and ADMIN_API_TOKEN must be set in the environment")
	}

	db, err := sql.Open("postgres", dsn)
	if err != nil {
		log.Fatalf("database open failed: %v", err)
	}
	defer db.Close()

	db.SetMaxOpenConns(10)
	db.SetMaxIdleConns(5)
	db.SetConnMaxLifetime(30 * time.Minute)

	if err := initSchema(db); err != nil {
		log.Fatalf("schema initialization failed: %v", err)
	}

	app := &App{
		db:         db,
		adminToken: adminToken,
		httpClient: &http.Client{Timeout: 6 * time.Second},
	}

	mux := http.NewServeMux()
	mux.HandleFunc("GET /health", app.handleHealth)
	mux.HandleFunc("GET /api/v1/nodes", app.requireAuth(app.handleListNodes))
	mux.HandleFunc("POST /api/v1/nodes", app.requireAuth(app.handleCreateNode))
	mux.HandleFunc("DELETE /api/v1/nodes/{id}", app.requireAuth(app.handleDeleteNode))
	mux.HandleFunc("GET /api/v1/egress", app.requireAuth(app.handleCheckEgress))

	server := &http.Server{
		Addr:              ":" + port,
		Handler:           mux,
		ReadHeaderTimeout: 5 * time.Second,
		ReadTimeout:       15 * time.Second,
		WriteTimeout:      15 * time.Second,
	}

	log.Printf("OMEGA TITAN control API listening on :%s", port)
	log.Fatal(server.ListenAndServe())
}

func initSchema(db *sql.DB) error {
	const ddl = `
CREATE TABLE IF NOT EXISTS omega_nodes (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    country_code VARCHAR(4) NOT NULL,
    city TEXT NOT NULL DEFAULT '',
    host TEXT NOT NULL,
    port INTEGER NOT NULL CHECK (port BETWEEN 1 AND 65535),
    protocol TEXT NOT NULL,
    share_uri TEXT NOT NULL DEFAULT '',
    expected_static_ip TEXT NOT NULL DEFAULT '',
    provider_name TEXT NOT NULL DEFAULT '',
    static_verified_by_provider BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);`
	if _, err := db.Exec(ddl); err != nil {
		return err
	}
	_, err := db.Exec(`ALTER TABLE omega_nodes ADD COLUMN IF NOT EXISTS share_uri TEXT NOT NULL DEFAULT ''`)
	return err
}

func (a *App) requireAuth(next http.HandlerFunc) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		auth := r.Header.Get("Authorization")
		token := strings.TrimPrefix(auth, "Bearer ")
		if auth == "" || token == auth || subtle.ConstantTimeCompare([]byte(token), []byte(a.adminToken)) != 1 {
			writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "unauthorized"})
			return
		}
		next(w, r)
	}
}

func (a *App) handleHealth(w http.ResponseWriter, r *http.Request) {
	if err := a.db.PingContext(r.Context()); err != nil {
		writeJSON(w, http.StatusServiceUnavailable, map[string]string{"status": "degraded"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]string{"status": "ok", "service": "omega-titan-control"})
}

func (a *App) handleListNodes(w http.ResponseWriter, r *http.Request) {
	rows, err := a.db.QueryContext(r.Context(), `
SELECT id, name, country_code, city, host, port, protocol, share_uri, expected_static_ip, provider_name, static_verified_by_provider, created_at
FROM omega_nodes
ORDER BY created_at DESC`)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query_failed"})
		return
	}
	defer rows.Close()

	nodes := make([]ServerNode, 0)
	for rows.Next() {
		var n ServerNode
		var created time.Time
		if err := rows.Scan(&n.ID, &n.Name, &n.CountryCode, &n.City, &n.Host, &n.Port, &n.Protocol, &n.ShareURI, &n.ExpectedStaticIP, &n.ProviderName, &n.StaticVerifiedByProvider, &created); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "scan_failed"})
			return
		}
		n.CreatedAt = created.UTC().Format(time.RFC3339)
		nodes = append(nodes, n)
	}
	writeJSON(w, http.StatusOK, map[string]any{"nodes": nodes})
}

func (a *App) handleCreateNode(w http.ResponseWriter, r *http.Request) {
	var in ServerNode
	dec := json.NewDecoder(http.MaxBytesReader(w, r.Body, 16*1024))
	dec.DisallowUnknownFields()
	if err := dec.Decode(&in); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "invalid_payload"})
		return
	}
	if err := validateNode(&in); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": err.Error()})
		return
	}

	_, err := a.db.ExecContext(r.Context(), `
INSERT INTO omega_nodes (id, name, country_code, city, host, port, protocol, share_uri, expected_static_ip, provider_name, static_verified_by_provider)
VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11)
ON CONFLICT (id) DO UPDATE SET
  name = EXCLUDED.name,
  country_code = EXCLUDED.country_code,
  city = EXCLUDED.city,
  host = EXCLUDED.host,
  port = EXCLUDED.port,
  protocol = EXCLUDED.protocol,
  share_uri = EXCLUDED.share_uri,
  expected_static_ip = EXCLUDED.expected_static_ip,
  provider_name = EXCLUDED.provider_name,
  static_verified_by_provider = EXCLUDED.static_verified_by_provider`,
		in.ID, in.Name, strings.ToUpper(in.CountryCode), in.City, in.Host, in.Port,
		in.Protocol, in.ShareURI, in.ExpectedStaticIP, in.ProviderName, in.StaticVerifiedByProvider,
	)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "save_failed"})
		return
	}
	writeJSON(w, http.StatusCreated, map[string]string{"status": "saved", "id": in.ID})
}

func (a *App) handleDeleteNode(w http.ResponseWriter, r *http.Request) {
	id := strings.TrimSpace(r.PathValue("id"))
	if id == "" || len(id) > 128 {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "invalid_id"})
		return
	}
	res, err := a.db.ExecContext(r.Context(), `DELETE FROM omega_nodes WHERE id = $1`, id)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "delete_failed"})
		return
	}
	affected, _ := res.RowsAffected()
	if affected == 0 {
		writeJSON(w, http.StatusNotFound, map[string]string{"error": "not_found"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]string{"status": "deleted"})
}

func (a *App) handleCheckEgress(w http.ResponseWriter, r *http.Request) {
	resp, err := a.httpClient.Get("https://api.ipify.org?format=json")
	if err != nil {
		writeJSON(w, http.StatusBadGateway, map[string]string{"error": "egress_lookup_failed"})
		return
	}
	defer resp.Body.Close()
	var body struct {
		IP string `json:"ip"`
	}
	if err := json.NewDecoder(resp.Body).Decode(&body); err != nil || body.IP == "" {
		writeJSON(w, http.StatusBadGateway, map[string]string{"error": "invalid_egress_response"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]string{"egress_ip": body.IP})
}

func validateNode(n *ServerNode) error {
	n.ID = strings.TrimSpace(n.ID)
	n.Name = strings.TrimSpace(n.Name)
	n.Host = strings.TrimSpace(n.Host)
	if n.ID == "" || len(n.ID) > 128 {
		return errors.New("valid id is required")
	}
	if n.Name == "" || n.Host == "" {
		return errors.New("name and host are required")
	}
	if n.Port < 1 || n.Port > 65535 {
		return errors.New("port must be between 1 and 65535")
	}
	if len(n.ShareURI) > 4096 {
		return errors.New("share_uri is too long")
	}
	if n.ShareURI != "" && !strings.HasPrefix(n.ShareURI, "vless://") && !strings.HasPrefix(n.ShareURI, "trojan://") {
		return errors.New("share_uri must be a vless:// or trojan:// URI")
	}
	if len(n.CountryCode) == 0 || len(n.CountryCode) > 4 {
		return errors.New("country_code is required")
	}
	return nil
}

func writeJSON(w http.ResponseWriter, status int, payload any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(payload)
}

func envOrDefault(k, fallback string) string {
	if v := strings.TrimSpace(os.Getenv(k)); v != "" {
		return v
	}
	return fallback
}
