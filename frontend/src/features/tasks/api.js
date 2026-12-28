import { request } from "@/lib/api";

const teamPath = (teamId) => `/api/teams/${encodeURIComponent(teamId)}`;

export function fetchTasks(teamId) {
  return request(`${teamPath(teamId)}/tasks`);
}

export function createTask(teamId, task) {
  return request(`${teamPath(teamId)}/tasks`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(task),
  });
}

const taskPath = (teamId, taskId) => `${teamPath(teamId)}/tasks/${encodeURIComponent(taskId)}`;

export function fetchTask(teamId, taskId) {
  return request(taskPath(teamId, taskId));
}

export function updateTask(teamId, taskId, task) {
  return request(taskPath(teamId, taskId), {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(task),
  });
}

export function deleteTask(teamId, taskId) {
  return request(taskPath(teamId, taskId), { method: "DELETE" });
}

export function changeTaskStatus(teamId, taskId, status) {
  return request(`${teamPath(teamId)}/tasks/${encodeURIComponent(taskId)}/status`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ status }),
  });
}

export function fetchMembers(teamId) {
  return request(`${teamPath(teamId)}/members`);
}
