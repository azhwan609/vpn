FROM golang:1.22-alpine AS builder
WORKDIR /src
COPY go.mod .
COPY main.go .
RUN go mod tidy && CGO_ENABLED=0 GOOS=linux go build -o /out/omega-api .

FROM alpine:3.20
RUN adduser -D -H omega
USER omega
COPY --from=builder /out/omega-api /usr/local/bin/omega-api
EXPOSE 8080
ENTRYPOINT ["/usr/local/bin/omega-api"]
