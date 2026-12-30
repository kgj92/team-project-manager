import { request } from "@/lib/api";

function send(method, path, body) {
  return request(path, {
    method,
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
}

export function changeName(name) {
  return send("PATCH", "/api/me", { name });
}

export function changePassword(currentPassword, newPassword) {
  return send("PUT", "/api/me/password", { currentPassword, newPassword });
}

export function deleteAccount(confirmTeamDeletion) {
  return request(`/api/me${confirmTeamDeletion ? "?confirmTeamDeletion=true" : ""}`, { method: "DELETE" });
}
