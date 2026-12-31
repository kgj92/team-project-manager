"use client";

import { useSyncExternalStore } from "react";

// 보드 필터(F4-3, F4-4). 탭을 옮겨도 남고 새로 고침하면 꺼지도록 메모리에만 둔다.
const OFF = { teamId: null, onlyMine: false, kind: null }; // kind: null | "late" | "soon" | "unassigned"
let current = OFF;
const listeners = new Set();

export const KIND_LABELS = { late: "지연", soon: "임박", unassigned: "미배정" };

function subscribe(listener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useBoardFilter(teamId) {
  const saved = useSyncExternalStore(
    subscribe,
    () => current,
    () => OFF
  );
  // 다른 팀에서 켠 필터는 적용하지 않는다.
  const filter = saved.teamId === teamId ? saved : OFF;

  function setFilter(changes) {
    current = { ...filter, ...changes, teamId };
    listeners.forEach((listener) => listener());
  }

  return [filter, setFilter];
}

export function matchesFilter(task, filter, myId) {
  if (filter.onlyMine && !task.assignees.some((assignee) => assignee.userId === myId)) return false;
  if (filter.kind === "late") return task.deadlineState === "LATE";
  if (filter.kind === "soon") return task.deadlineState === "SOON";
  if (filter.kind === "unassigned") return task.assignees.length === 0;
  return true;
}
