import { request } from "@/lib/api";

function post(path, body) {
  return request(path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: body ? JSON.stringify(body) : undefined,
  });
}

export function fetchMyTeams() {
  return request("/api/teams");
}

export function createTeam(name) {
  return post("/api/teams", { name });
}

export function fetchTeam(teamId) {
  return request(`/api/teams/${encodeURIComponent(teamId)}`);
}

export function fetchInvite(teamId) {
  return request(`/api/teams/${encodeURIComponent(teamId)}/invite`);
}

export function joinByCode(code) {
  return post("/api/teams/join-by-code", { code });
}

export function checkInvite(token) {
  return request(`/api/invites/${encodeURIComponent(token)}`);
}

export function joinByInvite(token) {
  return post(`/api/invites/${encodeURIComponent(token)}/join`);
}
