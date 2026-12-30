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

const teamPath = (teamId) => `/api/teams/${encodeURIComponent(teamId)}`;

export function reissueInvite(teamId) {
  return post(`${teamPath(teamId)}/invite/reissue`);
}

export function removeMember(teamId, userId) {
  return request(`${teamPath(teamId)}/members/${encodeURIComponent(userId)}`, { method: "DELETE" });
}

export function changeLeader(teamId, userId) {
  return post(`${teamPath(teamId)}/leader`, { userId });
}

export function leaveTeam(teamId, confirmTeamDeletion) {
  const query = confirmTeamDeletion ? "?confirmTeamDeletion=true" : "";
  return request(`${teamPath(teamId)}/members/me${query}`, { method: "DELETE" });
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
