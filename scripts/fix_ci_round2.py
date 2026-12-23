import pathlib

def patch(path, reps):
    p = pathlib.Path(path)
    t = p.read_text(encoding='utf-8')
    for a, b in reps:
        assert t.count(a) == 1, f'{path}: anchor not unique x{t.count(a)}: {a[:70]!r}'
        t = t.replace(a, b, 1)
    p.write_text(t, encoding='utf-8')
    print('patched', path)

# Go: err was scoped inside the if; declare it for the migration statement
patch('server/backend/main.go', [
    ("\t_, err = db.Exec(`ALTER TABLE omega_nodes ADD COLUMN IF NOT EXISTS share_uri TEXT NOT NULL DEFAULT ''`)",
     "\t_, err := db.Exec(`ALTER TABLE omega_nodes ADD COLUMN IF NOT EXISTS share_uri TEXT NOT NULL DEFAULT ''`)"),
])

# Moshi KSP: @JsonClass(generateAdapter=true) cannot be applied to private classes
patch('app/src/main/java/com/example/omega/ControlPlaneApiClient.kt', [
    ('private data class EgressDto', 'internal data class EgressDto'),
    ('private data class NodesResponseDto', 'internal data class NodesResponseDto'),
])
print('round2 fixes applied ok')
