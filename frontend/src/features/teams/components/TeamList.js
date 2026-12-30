"use client";

import { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import Topbar from "@/components/Topbar";
import { clearFlash, getFlash, setFlash } from "@/lib/invite";
import { createTeam, fetchMyTeams, joinByCode } from "../api";

export default function TeamList() {
  const router = useRouter();
  const [teams, setTeams] = useState(null);
  const [loadError, setLoadError] = useState("");
  const [notice] = useState(() => getFlash()?.notice ?? "");
  const [modal, setModal] = useState(null); // null | "create" | "join"
  const [value, setValue] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const load = useCallback(async () => {
    setLoadError("");
    try {
      const data = await fetchMyTeams();
      setTeams(data.teams);
    } catch (e) {
      setLoadError(e.message);
    }
  }, []);

  useEffect(() => {
    clearFlash();
    load();
  }, [load]);

  function open(type) {
    setModal(type);
    setValue("");
    setError("");
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (submitting) return;
    if (!value.trim()) {
      setError(modal === "create" ? "팀 이름을 입력해 주세요." : "초대 코드를 입력해 주세요.");
      return;
    }
    setSubmitting(true);
    setError("");
    try {
      const result = modal === "create" ? await createTeam(value) : await joinByCode(value);
      if (modal === "create") setFlash({ openInvite: true });
      router.push(`/teams/${result.teamId}/board`);
    } catch (e) {
      setError(e.fieldErrors?.[0]?.message || e.message);
      setSubmitting(false);
      // 처리됐는지 알 수 없으면 목록을 다시 확인한다.
      if (e.unknownResult) load();
    }
  }

  return (
    <>
      <Topbar />
      <main className="page">
        <div className="page-title">
          <h1>내 팀</h1>
          <div className="actions">
            <button type="button" className="btn" onClick={() => open("join")}>
              초대 코드로 참여
            </button>
            <button type="button" className="btn primary" onClick={() => open("create")}>
              + 팀 만들기
            </button>
          </div>
        </div>
        {notice && (
          <div className="banner" role="alert">
            {notice}
          </div>
        )}
        {loadError && (
          <div className="banner load-error" role="alert">
            팀 목록을 불러오지 못했습니다. {loadError}{" "}
            <button type="button" className="btn small" onClick={load}>
              다시 불러오기
            </button>
          </div>
        )}
        {!teams && !loadError && <p className="muted">팀 목록을 불러오는 중입니다.</p>}
        {teams?.length === 0 && (
          <div className="empty">
            <p>아직 속한 팀이 없습니다.</p>
            <div className="actions">
              <button type="button" className="btn primary" onClick={() => open("create")}>
                + 팀 만들기
              </button>
              <button type="button" className="btn" onClick={() => open("join")}>
                초대 코드로 참여
              </button>
            </div>
          </div>
        )}
        {teams?.length > 0 && (
          <div className="team-grid">
            {teams.map((team) => (
              <Link key={team.teamId} href={`/teams/${team.teamId}/board`} className="team-card">
                <h2>{team.name}</h2>
                <div>
                  <span className={team.myRole === "LEADER" ? "badge leader" : "badge member"}>
                    {team.myRole === "LEADER" ? "팀장" : "팀원"}
                  </span>{" "}
                  <span className="muted small">팀원 {team.memberCount}명</span>
                </div>
              </Link>
            ))}
          </div>
        )}
      </main>

      {modal && (
        <>
          <div className="overlay confirm-overlay" onClick={() => !submitting && setModal(null)} />
          <div
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-label={modal === "create" ? "팀 만들기" : "초대 코드로 참여"}
            onKeyDown={(e) => e.key === "Escape" && !submitting && setModal(null)}
          >
            <form onSubmit={handleSubmit} noValidate>
              <h2>{modal === "create" ? "팀 만들기" : "초대 코드로 참여"}</h2>
              <div className="field">
                <label htmlFor="m-value">{modal === "create" ? "팀 이름" : "초대 코드"}</label>
                <input
                  key={modal}
                  id="m-value"
                  type="text"
                  autoFocus
                  maxLength={modal === "create" ? 30 : 8}
                  style={modal === "join" ? { textTransform: "uppercase" } : undefined}
                  value={value}
                  onChange={(e) => setValue(e.target.value)}
                />
                {error && (
                  <span className="error" role="alert">
                    {error}
                  </span>
                )}
                <span className="hint">{modal === "create" ? "1~30자. 만든 사람이 팀장이 됩니다." : "영문·숫자 8자리"}</span>
              </div>
              <div className="actions">
                <button type="button" className="btn" onClick={() => setModal(null)} disabled={submitting}>
                  취소
                </button>
                <button type="submit" className="btn primary" disabled={submitting}>
                  {modal === "create" ? "만들기" : "참여하기"}
                </button>
              </div>
            </form>
          </div>
        </>
      )}
    </>
  );
}
