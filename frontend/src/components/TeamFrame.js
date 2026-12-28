import Link from "next/link";

const TABS = [
  ["board", "보드"],
  ["dashboard", "대시보드"],
];

export default function TeamFrame({ teamId, tab, summary, onAdd, children }) {
  return (
    <>
      <header className="topbar">
        <span className="brand">팀플랜</span>
      </header>
      <main className="page">
        <div className="team-head">
          <h1>개발용 팀</h1>
          {onAdd && (
            <button type="button" className="btn primary" onClick={onAdd}>
              + 업무 추가
            </button>
          )}
        </div>
        {summary && (
          <div className="summary-strip" aria-label="요약">
            <span className="chip">
              진행률 <b>{summary.done}/{summary.total}</b>
            </span>
            <span className="chip" style={summary.late ? { color: "var(--late)" } : undefined}>
              지연 <b>{summary.late}</b>
            </span>
            <span className="chip">
              임박 <b>{summary.soon}</b>
            </span>
            <span className="chip">
              미배정 <b>{summary.unassigned}</b>
            </span>
          </div>
        )}
        <nav className="tabs">
          {TABS.map(([key, label]) => (
            <Link key={key} href={`/teams/${encodeURIComponent(teamId)}/${key}`} className="tab" aria-current={tab === key ? "page" : undefined}>
              {label}
            </Link>
          ))}
        </nav>
        {children}
      </main>
    </>
  );
}
