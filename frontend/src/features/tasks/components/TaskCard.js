import { COLUMNS } from "../columns";
import { avatarColor, BADGES, shortDate } from "../format";


export default function TaskCard({ task, status, busy, dragging, menuOpen, onOpen, onToggleMenu, onSelectStatus, onDragStart, onDragEnd }) {
  const badge = BADGES[task.deadlineState];
  return (
    <article
      className={dragging ? "card dragging" : "card"}
      draggable={!busy}
      aria-busy={busy}
      onDragStart={(event) => {
        event.dataTransfer.effectAllowed = "move";
        event.dataTransfer.setData("text/plain", String(task.taskId));
        onDragStart(task.taskId);
      }}
      onDragEnd={onDragEnd}
    >
      <button type="button" className="card-title" onClick={() => onOpen(task.taskId)}>
        {task.title}
      </button>
      <div className="card-meta">
        <span>{task.dueDate ? `${shortDate(task.dueDate)} 마감` : "마감일 없음"}</span>
        {badge && <span className={`badge ${badge[0]}`}>{badge[1]}</span>}
      </div>
      <div className="card-foot">
        <div className="assignees">
        {task.assignees.length === 0 ? (
          <span className="unassigned">미배정</span>
        ) : (
          <>
            {task.assignees.map((assignee) => (
              <span
                key={assignee.userId}
                className="avatar"
                style={{ background: avatarColor(assignee.userId) }}
                title={assignee.name}
              >
                {assignee.name.charAt(0)}
              </span>
            ))}
            <span className="muted">{task.assignees.map((assignee) => assignee.name).join(", ")}</span>
          </>
        )}
        </div>
        <div className="menu-wrap">
          <button
            type="button"
            className="btn small"
            aria-haspopup="true"
            aria-expanded={menuOpen}
            disabled={busy}
            onClick={() => onToggleMenu(task.taskId)}
          >
            {busy ? "변경 중…" : "상태 변경"}
          </button>
          {menuOpen && (
            <div className="menu">
              {COLUMNS.map((column) => (
                <button
                  key={column.status}
                  type="button"
                  className={column.status === status ? "current" : ""}
                  onClick={() => onSelectStatus(task.taskId, column.status)}
                >
                  {column.status === status ? "✓ " : ""}
                  {column.label}
                </button>
              ))}
            </div>
          )}
        </div>
      </div>
    </article>
  );
}
