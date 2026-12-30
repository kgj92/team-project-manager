import { request } from "@/lib/api";

function post(path, body) {
  return request(path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
}

export function signup(form) {
  return post("/api/auth/signup", form);
}

export function login(form) {
  return post("/api/auth/login", form);
}

export function requestPasswordReset(email) {
  return post("/api/auth/password-reset/request", { email });
}

export function confirmPasswordReset(token, newPassword) {
  return post("/api/auth/password-reset/confirm", { token, newPassword });
}

export function fetchMe() {
  return request("/api/me");
}
