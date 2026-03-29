// Empty string = same origin as the static site (nginx proxies /auth and /api to the gateway).
// Only set to http://localhost:8080 if you run the HTML without Docker/nginx.
export const API_BASE = '';