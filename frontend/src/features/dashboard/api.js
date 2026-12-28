import { request } from "@/lib/api";

export function fetchDashboard(teamId) {
  return request(`/api/teams/${encodeURIComponent(teamId)}/dashboard`);
}
