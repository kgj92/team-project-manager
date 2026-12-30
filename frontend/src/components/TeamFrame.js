"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import Topbar from "@/components/Topbar";
import { fetchTeam } from "@/features/teams/api";
import InvitePopover from "@/features/teams/components/InvitePopover";
import { clearFlash, getFlash } from "@/lib/invite";

const TABS = [
  ["board", "보드"],
  ["dashboard", "대시보드"],
  ["members", "팀원"],
];

export default function TeamFrame({ teamId, tab, summary, onAdd, children }) {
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
