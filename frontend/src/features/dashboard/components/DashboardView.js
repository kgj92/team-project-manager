import { avatarColor, BADGES, shortDate } from "@/features/tasks/format";

function Stat({ label, value, color, className = "stat" }) {
  return (
    <div className={className}>
      <div className="label">
        <span className="dot" style={{ background: color }} />
        {label}
      </div>
      <div className="num">{value}</div>
    </div>
  );
}

export default function DashboardView({ data, onOpen, onAdd }) {
  const { summary, workloads, attentionTasks } = data;

  if (summary.total === 0) {
    return (
      <div className="empty">
        <p>업무가 없어 아직 보여줄 현황이 없습니다.</p>
        <div className="actions">
          <button type="button" className="btn primary" onClick={onAdd}>
            + 업무 추가
          </button>
        </div>
      </div>
    );
  }

  const percent = Math.round((summary.done / summary.total) * 100);
  // 막대 길이의 기준: 가장 큰 업무량 또는 미배정 건수
  let max = Math.max(1, summary.unassigned);
  for (const workload of workloads) {
    max = Math.max(max, workload.load);
  }

  return (
    <>
      <div className="stat-grid">
        <Stat label="전체" value={summary.total} color="var(--muted)" />
        <Stat label="완료" value={summary.done} color="var(--done)" />
        <Stat label="진행 중" value={summary.inProgress} color="var(--doing)" />
        <Stat label="지연·임박" value={summary.late + summary.soon} color="var(--late)" className={summary.late ? "stat warn" : "stat"} />
        <Stat label="미배정" value={summary.unassigned} color="#a9a28f" className="stat unas" />
      </div>
      <div className="panel-grid">
        <div className="box">
          <h2>전체 진행률</h2>
          <div className="progress-line">
            {percent}% <span className="muted small progress-count">({summary.done}/{summary.total}건)</span>
          </div>
          <div className="bar">
            <span style={{ width: `${percent}%` }} />
          </div>
          <p className="hint progress-note">미배정 업무도 전체에 포함됩니다.</p>
        </div>
        <div className="box">
          <h2>팀원별 업무량</h2>
          {workloads.map((workload) => (
            <div className="work-row" key={workload.userId}>
              <span className="who">
                <span className="avatar" style={{ background: avatarColor(workload.userId) }}>
                  {workload.name.charAt(0)}
                </span>
                {workload.name}
              </span>
              <div className="bar">
                <span style={{ width: `${(workload.load / max) * 100}%` }} />
              </div>
              <span className="val">{workload.load.toFixed(1)}건</span>
            </div>
          ))}
          <div className="work-row unassigned-row">
            <span className="who">
              <span className="avatar none">?</span>미배정
            </span>
            <div className="bar">
              <span style={{ width: `${(summary.unassigned / max) * 100}%` }} />
            </div>
            <span className="val">{summary.unassigned}건</span>
          </div>
          <p className="hint">완료한 업무도 포함하고, 공동 업무는 담당자 수로 나눠서 계산합니다.</p>
        </div>
      </div>
      <div className="box">
        <h2>지연·임박 업무</h2>
        {attentionTasks.length === 0 ? (
          <p className="muted">지연되거나 마감이 임박한 업무가 없습니다.</p>
        ) : (
          attentionTasks.map((task) => (
            <button type="button" className="list-item" key={task.taskId} onClick={() => onOpen(task.taskId)}>
              <span>
                <span className="li-title">{task.title}</span>
                <br />
                <span className="muted small">
                  {task.assignees.length ? task.assignees.map((assignee) => assignee.name).join(", ") : "미배정"}
                </span>
              </span>
              <span className="li-side">
                <span className={`badge ${BADGES[task.deadlineState][0]}`}>{BADGES[task.deadlineState][1]}</span>
                <br />
                <span className="muted small">{shortDate(task.dueDate)}</span>
              </span>
            </button>
          ))
        )}
      </div>
    </>
  );
}
