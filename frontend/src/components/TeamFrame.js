"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import Topbar from "@/components/Topbar";
import { fetchTasks } from "@/features/tasks/api";
import { KIND_LABELS, useBoardFilter } from "@/features/tasks/filter";
import { fetchTeam } from "@/features/teams/api";
import InvitePopover from "@/features/teams/components/InvitePopover";
import { clearFlash, getFlash } from "@/lib/invite";

const TABS = [
  ["board", "보드"],
  ["dashboard", "대시보드"],
  ["members", "팀원"],
];

export default function TeamFrame({ teamId, tab, summary, onAdd, children }) {
  const router = useRouter();
  const [filter, setFilter] = useBoardFilter(teamId);
  const [ownSummary, setOwnSummary] = useState(null);
  const [team, setTeam] = useState(null);
  const [teamError, setTeamError] = useState(null); // ApiError
  // 팀을 만든 직후에는 초대 안내를 펼쳐 보여준다.
  const [inviteOpen, setInviteOpen] = useState(() => Boolean(getFlash()?.openInvite));

  useEffect(() => {
    clearFlash();
    fetchTeam(teamId)
      .then(setTeam)
      .catch(setTeamError);
  }, [teamId]);

  // 팀원 탭은 업무 목록을 쓰지 않으므로 요약 숫자를 여기서 가져온다.
  useEffect(() => {
    if (tab !== "members") return;
    // 실패하면 요약 스트립만 숨긴다.
    fetchTasks(teamId)
      .then((data) => setOwnSummary(data.summary))
      .catch(() => {});
  }, [teamId, tab]);

  const counts = summary ?? ownSummary;

  // 같은 항목을 다시 누르면 해제한다. 다른 탭에서 누르면 보드로 이동한다(F4-4).
  function selectKind(kind) {
    setFilter({ kind: filter.kind === kind ? null : kind });
    if (tab !== "board") router.push(`/teams/${encodeURIComponent(teamId)}/board`);
  }

  useEffect(() => {
    if (!inviteOpen) return;
    function handlePointerDown(event) {
      if (!event.target.closest(".invite-wrap")) setInviteOpen(false);
    }
    function handleKeyDown(event) {
      if (event.key === "Escape") setInviteOpen(false);
    }
    document.addEventListener("pointerdown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("pointerdown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [inviteOpen]);

  // 없는 팀이나 멤버가 아닌 팀은 팀 정보 없이 안내만 보여준다(ui-spec 2.6).
  if (teamError?.code === "NOT_A_MEMBER" || teamError?.code === "TEAM_NOT_FOUND") {
    return (
      <>
        <Topbar />
        <main className="page">
          <div className="empty">
            <p>{teamError.message}</p>
            <div className="actions">
              <Link href="/teams" className="btn primary">
                내 팀 목록
              </Link>
            </div>
          </div>
        </main>
      </>
    );
  }

  return (
    <>
      <Topbar />
      <main className="page">
        <div className="team-head">
          <div className="actions">
            <Link href="/teams" className="btn small">
              ← 내 팀
            </Link>
            <h1>{team?.name ?? "팀"}</h1>
            {team && (
              <span className={team.myRole === "LEADER" ? "badge leader" : "badge member"}>
                {team.myRole === "LEADER" ? "팀장" : "팀원"}
              </span>
            )}
          </div>
          <div className="actions">
            <div className="menu-wrap invite-wrap">
              <button type="button" className="btn" aria-expanded={inviteOpen} onClick={() => setInviteOpen(!inviteOpen)}>
                초대
              </button>
              {inviteOpen && <InvitePopover teamId={teamId} />}
            </div>
            {onAdd && (
              <button type="button" className="btn primary" onClick={onAdd}>
                + 업무 추가
              </button>
            )}
          </div>
        </div>
        {teamError && (
          <p className="error" role="alert">
            팀 정보를 불러오지 못했습니다. {teamError.message}
          </p>
        )}
        {counts && (
          <div className="summary-strip" aria-label="요약">
            <span className="chip">
              진행률 <b>{counts.done}/{counts.total}</b>
            </span>
            {Object.entries(KIND_LABELS).map(([kind, label]) => (
              <button
                key={kind}
                type="button"
                className={filter.kind === kind ? "chip on" : "chip"}
                aria-pressed={filter.kind === kind}
                style={kind === "late" && counts.late && filter.kind !== kind ? { color: "var(--late)" } : undefined}
                onClick={() => selectKind(kind)}
              >
                {label} <b>{counts[kind]}</b>
              </button>
            ))}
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
