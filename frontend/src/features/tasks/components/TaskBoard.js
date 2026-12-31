"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import TeamFrame from "@/components/TeamFrame";
import { fetchMe } from "@/features/auth/api";
import { changeTaskStatus, fetchTasks } from "../api";
import { COLUMNS } from "../columns";
import { KIND_LABELS, matchesFilter, useBoardFilter } from "../filter";
import TaskCard from "./TaskCard";
import TaskPanel from "./TaskPanel";

export default function TaskBoard({ teamId }) {
  const [board, setBoard] = useState(null); // API 응답 { tasks, summary }
  const [myId, setMyId] = useState(null);
  const [filter, setFilter] = useBoardFilter(teamId);
  const [loadError, setLoadError] = useState("");
  const [loading, setLoading] = useState(true);
  const [panel, setPanel] = useState(null); // null | { taskId: 상세 대상, 등록이면 null }
  const [activeColumn, setActiveColumn] = useState("TODO");
  const [toast, setToast] = useState("");
  // 서버 응답을 기다리는 상태 변경 { taskId: 옮길 상태 }. 실패해서 지우면 카드가 원래 열로 돌아간다.
  const [pending, setPending] = useState({});
  const pendingRef = useRef(new Set());
  const [changeError, setChangeError] = useState("");
  const [menuFor, setMenuFor] = useState(null);
  const [dragId, setDragId] = useState(null);
  const [overColumn, setOverColumn] = useState(null);
  // 늦게 도착한 이전 응답이 새 목록을 덮어쓰지 않게 한다.
  const latestRequest = useRef(0);

  const loadTasks = useCallback(async () => {
    const requestNumber = ++latestRequest.current;
    setLoading(true);
    try {
      const [me, data] = await Promise.all([fetchMe(), fetchTasks(teamId)]);
      if (requestNumber !== latestRequest.current) return;
      setMyId(me.userId);
      setBoard(data);
      setLoadError("");
    } catch (error) {
      if (requestNumber !== latestRequest.current) return;
      // 접근할 수 없는 팀이면 이전에 받은 내용을 남기지 않는다.
      if (error.code === "NOT_A_MEMBER" || error.code === "TEAM_NOT_FOUND") setBoard(null);
      setLoadError(error.message);
    }
    setLoading(false);
  }, [teamId]);

  useEffect(() => {
    loadTasks();
  }, [loadTasks]);

  useEffect(() => {
    if (!toast) return;
    const timer = setTimeout(() => setToast(""), 2200);
    return () => clearTimeout(timer);
  }, [toast]);

  useEffect(() => {
    if (menuFor === null) return;
    function handlePointerDown(event) {
      if (!event.target.closest(".menu-wrap")) setMenuFor(null);
    }
    function handleKeyDown(event) {
      if (event.key === "Escape") setMenuFor(null);
    }
    document.addEventListener("pointerdown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("pointerdown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [menuFor]);

  const statusOf = (task) => pending[task.taskId] ?? task.status;

  // 실패하면 오류를 돌려준다. 패널은 그 오류를 패널 안에 보여준다.
  async function moveTask(taskId, status, title) {
    // 같은 업무의 변경이 끝나기 전에는 다시 보내지 않는다.
    if (pendingRef.current.has(taskId)) return null;
    let failure = null;

    pendingRef.current.add(taskId);
    setPending((prev) => ({ ...prev, [taskId]: status }));
    setChangeError("");
    try {
      const updated = await changeTaskStatus(teamId, taskId, status);
      setBoard(
        (prev) =>
          prev && {
            ...prev,
            tasks: prev.tasks.map((item) =>
              item.taskId === taskId ? { ...item, status: updated.status, deadlineState: updated.deadlineState } : item
            ),
          }
      );
      const label = COLUMNS.find((column) => column.status === updated.status).label;
      setToast(`“${title}” 업무를 “${label}” 상태로 옮겼습니다`);
      loadTasks(); // 요약 숫자를 서버 값으로 맞춘다.
    } catch (error) {
      failure = error;
      setChangeError(
        error.unknownResult
          ? `“${title}” 업무의 상태가 바뀌었는지 확인하지 못했습니다. ${error.message}`
          : `“${title}” 업무의 상태를 바꾸지 못했습니다. ${error.message}`
      );
      if (error.unknownResult || error.code) loadTasks();
    }
    pendingRef.current.delete(taskId);
    setPending((prev) => {
      const next = { ...prev };
      delete next[taskId];
      return next;
    });
    return failure;
  }

  // 카드 메뉴와 드래그: 지금과 같은 상태면 요청하지 않는다.
  function moveCard(taskId, status) {
    setMenuFor(null);
    const task = board.tasks.find((item) => item.taskId === taskId);
    if (task && task.status !== status) moveTask(taskId, status, task.title);
  }

  function endDrag() {
    setDragId(null);
    setOverColumn(null);
  }

  function handleDragOver(event, status) {
    if (dragId === null) return;
    event.preventDefault();
    setOverColumn(status);
  }

  function handleDrop(event, status) {
    if (dragId === null) return;
    event.preventDefault();
    moveCard(dragId, status);
    endDrag();
  }

  const closePanel = useCallback(() => setPanel(null), []);

  function handleSaved(message) {
    setPanel(null);
    setToast(message);
    loadTasks();
  }

  function handleDeleted(taskId) {
    // 목록을 다시 불러오지 못해도 삭제한 카드가 남지 않게 한다.
    setBoard((prev) => prev && { ...prev, tasks: prev.tasks.filter((task) => task.taskId !== taskId) });
    handleSaved("업무를 삭제했습니다");
  }

  // 다른 곳에서 이미 삭제된 업무
  const handleGone = useCallback(
    (message) => {
      setPanel(null);
      setToast(message);
      loadTasks();
    },
    [loadTasks]
  );

  const summary = board?.summary;
  const visibleTasks = board?.tasks.filter((task) => matchesFilter(task, filter, myId)) ?? [];
  const tasksOf = (status) => visibleTasks.filter((task) => statusOf(task) === status);
  const filtered = filter.onlyMine || filter.kind !== null;

  return (
    <>
      <TeamFrame teamId={teamId} tab="board" summary={summary} onAdd={board ? () => setPanel({ taskId: null }) : null}>
        {loadError && (
          <div className="banner load-error" role="alert">
            {board ? "업무 목록을 새로 불러오지 못했습니다. 아래는 이전 목록입니다. " : "업무 목록을 불러오지 못했습니다. "}
            {loadError}{" "}
            <button type="button" className="btn small" onClick={loadTasks} disabled={loading}>
              다시 불러오기
            </button>
          </div>
        )}
        {changeError && (
          <div className="banner load-error" role="alert">
            {changeError}{" "}
            <button type="button" className="btn small" onClick={() => setChangeError("")}>
              닫기
            </button>
          </div>
        )}
        {!board && loading && <p className="muted">업무 목록을 불러오는 중입니다.</p>}

        {board && (
          <>
            {board.tasks.length === 0 ? (
              <div className="empty">
                <p>아직 등록된 업무가 없습니다.</p>
                <div className="actions">
                  <button type="button" className="btn primary" onClick={() => setPanel({ taskId: null })}>
                    + 첫 업무 추가
                  </button>
                </div>
              </div>
            ) : (
              <>
                <div className="toolbar">
                  <div className="actions">
                    <label className="check" style={{ margin: 0 }}>
                      <input type="checkbox" checked={filter.onlyMine} onChange={(event) => setFilter({ onlyMine: event.target.checked })} />
                      내 업무만 보기
                    </label>
                    {filter.kind && (
                      <button type="button" className="chip on" onClick={() => setFilter({ kind: null })}>
                        {KIND_LABELS[filter.kind]} 필터 ✕
                      </button>
                    )}
                  </div>
                  <span className="hint drag-hint">카드를 끌어서 놓거나 “상태 변경”으로 옮길 수 있습니다.</span>
                </div>
                {filtered && visibleTasks.length === 0 && (
                  <p className="muted" role="status">
                    {filter.kind ? "조건에 맞는 업무가 없습니다." : "내가 담당자인 업무가 없습니다."}
                  </p>
                )}
                <div className="col-tabs" role="tablist" aria-label="보드 열">
                  {COLUMNS.map((column) => (
                    <button
                      key={column.status}
                      type="button"
                      className="col-tab"
                      role="tab"
                      aria-selected={activeColumn === column.status}
                      onClick={() => {
                        setActiveColumn(column.status);
                        setMenuFor(null);
                      }}
                    >
                      <span className="dot" style={{ background: column.color }} />
                      {column.label} <b>{tasksOf(column.status).length}</b>
                    </button>
                  ))}
                </div>
                <div className="board">
                  {COLUMNS.map((column) => (
                    <section
                      key={column.status}
                      className={[
                        "column",
                        activeColumn === column.status ? "col-active" : "",
                        overColumn === column.status ? "over" : "",
                      ].join(" ")}
                      onDragOver={(event) => handleDragOver(event, column.status)}
                      onDrop={(event) => handleDrop(event, column.status)}
                      aria-label={column.label}
                    >
                      <h2>
                        <span>
                          <span className="dot" style={{ background: column.color }} />
                          {column.label}
                        </span>
                        <span className="count">{tasksOf(column.status).length}</span>
                      </h2>
                      {tasksOf(column.status).length === 0 ? (
                        <p className="col-empty">{filtered ? "조건에 맞는 업무가 없습니다." : "업무가 없습니다."}</p>
                      ) : (
                        tasksOf(column.status).map((task) => (
                          <TaskCard
                            key={task.taskId}
                            task={task}
                            status={column.status}
                            busy={task.taskId in pending}
                            dragging={dragId === task.taskId}
                            menuOpen={menuFor === task.taskId}
                            onToggleMenu={(taskId) => setMenuFor(menuFor === taskId ? null : taskId)}
                            onOpen={(taskId) => {
                              setMenuFor(null);
                              setPanel({ taskId });
                            }}
                            onSelectStatus={moveCard}
                            onDragStart={setDragId}
                            onDragEnd={endDrag}
                          />
                        ))
                      )}
                    </section>
                  ))}
                </div>
              </>
            )}
          </>
        )}
      </TeamFrame>

      {panel && (
        <TaskPanel
          key={panel.taskId ?? "new"}
          teamId={teamId}
          taskId={panel.taskId}
          statusBusy={panel.taskId !== null && panel.taskId in pending}
          onChangeStatus={moveTask}
          onClose={closePanel}
          onSaved={handleSaved}
          onDeleted={handleDeleted}
          onGone={handleGone}
          onUnknownResult={loadTasks}
        />
      )}
      {toast && (
        <div className="toast" role="status">
          {toast}
        </div>
      )}
    </>
  );
}
