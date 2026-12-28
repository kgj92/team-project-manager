"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import TeamFrame from "@/components/TeamFrame";
import { changeTaskStatus } from "@/features/tasks/api";
import TaskPanel from "@/features/tasks/components/TaskPanel";
import { fetchDashboard } from "../api";
import DashboardView from "./DashboardView";

export default function Dashboard({ teamId }) {
  const [data, setData] = useState(null); // API 응답 { summary, workloads, attentionTasks }
  const [loadError, setLoadError] = useState("");
  const [loading, setLoading] = useState(true);
  const [panel, setPanel] = useState(null); // null | { taskId: 상세 대상, 등록이면 null }
  const [statusBusy, setStatusBusy] = useState(false);
  const [toast, setToast] = useState("");
  const latestRequest = useRef(0);

  const load = useCallback(async () => {
    const requestNumber = ++latestRequest.current;
    setLoading(true);
    try {
      const result = await fetchDashboard(teamId);
      if (requestNumber !== latestRequest.current) return;
      setData(result);
      setLoadError("");
    } catch (error) {
      if (requestNumber !== latestRequest.current) return;
      if (error.code === "NOT_A_MEMBER" || error.code === "TEAM_NOT_FOUND") setData(null);
      setLoadError(error.message);
    }
    setLoading(false);
  }, [teamId]);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    if (!toast) return;
    const timer = setTimeout(() => setToast(""), 2200);
    return () => clearTimeout(timer);
  }, [toast]);

  const closePanel = useCallback(() => setPanel(null), []);

  // 저장·삭제 뒤, 또는 다른 곳에서 삭제된 업무를 만났을 때
  const closeAndReload = useCallback(
    (message) => {
      setPanel(null);
      setToast(message);
      load();
    },
    [load]
  );

  // 패널의 상태 선택. 실패하면 오류를 돌려주고 패널이 보여준다.
  async function changeStatus(taskId, status) {
    setStatusBusy(true);
    let failure = null;
    try {
      await changeTaskStatus(teamId, taskId, status);
      setToast("상태를 바꿨습니다");
      load();
    } catch (error) {
      failure = error;
      if (error.unknownResult) load();
    }
    setStatusBusy(false);
    return failure;
  }

  return (
    <>
      <TeamFrame teamId={teamId} tab="dashboard" summary={data?.summary} onAdd={data ? () => setPanel({ taskId: null }) : null}>
        {loadError && (
          <div className="banner load-error" role="alert">
            {data ? "현황을 새로 불러오지 못했습니다. 아래는 이전 내용입니다. " : "현황을 불러오지 못했습니다. "}
            {loadError}{" "}
            <button type="button" className="btn small" onClick={load} disabled={loading}>
              다시 불러오기
            </button>
          </div>
        )}
        {!data && loading && <p className="muted">현황을 불러오는 중입니다.</p>}
        {data && <DashboardView data={data} onOpen={(taskId) => setPanel({ taskId })} onAdd={() => setPanel({ taskId: null })} />}
      </TeamFrame>

      {panel && (
        <TaskPanel
          key={panel.taskId ?? "new"}
          teamId={teamId}
          taskId={panel.taskId}
          statusBusy={statusBusy}
          onChangeStatus={changeStatus}
          onClose={closePanel}
          onSaved={closeAndReload}
          onDeleted={() => closeAndReload("업무를 삭제했습니다")}
          onGone={closeAndReload}
          onUnknownResult={load}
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
