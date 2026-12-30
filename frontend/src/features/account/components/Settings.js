"use client";

import { useCallback, useEffect, useState } from "react";
import Topbar from "@/components/Topbar";
import { fetchMe } from "@/features/auth/api";
import { clearPendingInvite } from "@/lib/invite";
import { clearToken, setToken } from "@/lib/token";
import { changeName, changePassword, deleteAccount } from "../api";

function errorOf(error) {
  return error.fieldErrors?.[0]?.message || error.message;
}

export default function Settings() {
  const [me, setMe] = useState(null);
  const [loadError, setLoadError] = useState("");

  const [name, setName] = useState("");
  const [nameResult, setNameResult] = useState({}); // { error } | { done }
  const [savingName, setSavingName] = useState(false);

  const [current, setCurrent] = useState("");
  const [next, setNext] = useState("");
  const [passwordResult, setPasswordResult] = useState({});
  const [savingPassword, setSavingPassword] = useState(false);

  const [deleting, setDeleting] = useState(null); // null | { teams: 함께 삭제되는 팀 }
  const [deleteError, setDeleteError] = useState("");
  const [submittingDelete, setSubmittingDelete] = useState(false);

  const load = useCallback(async () => {
    setLoadError("");
    try {
      const data = await fetchMe();
      setMe(data);
      setName(data.name);
    } catch (e) {
      setLoadError(e.message);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function handleName(event) {
    event.preventDefault();
    if (!name.trim()) {
      setNameResult({ error: "이름을 입력해 주세요." });
      return;
    }
    setSavingName(true);
    setNameResult({});
    try {
      const data = await changeName(name);
      setMe(data);
      setName(data.name);
      setNameResult({ done: "이름을 바꿨습니다." });
    } catch (e) {
      setNameResult({ error: errorOf(e) });
    }
    setSavingName(false);
  }

  async function handlePassword(event) {
    event.preventDefault();
    if (!current || !next) {
      setPasswordResult({ error: "현재 비밀번호와 새 비밀번호를 입력해 주세요." });
      return;
    }
    setSavingPassword(true);
    setPasswordResult({});
    try {
      const data = await changePassword(current, next);
      // 이전 토큰은 모두 거부되므로 새 토큰으로 바꿔 이 브라우저의 로그인을 유지한다.
      setToken(data.accessToken);
      setCurrent("");
      setNext("");
      setPasswordResult({ done: "비밀번호를 바꿨습니다. 다른 기기는 로그아웃됩니다." });
    } catch (e) {
      let message = errorOf(e);
      if (e.code === "TOO_MANY_ATTEMPTS") message += " 이 동안에는 로그인도 할 수 없습니다.";
      if (e.unknownResult) message = `비밀번호가 바뀌었는지 확인하지 못했습니다. ${e.message}`;
      setPasswordResult({ error: message });
    }
    setSavingPassword(false);
  }

  async function handleDelete() {
    setSubmittingDelete(true);
    setDeleteError("");
    try {
      await deleteAccount(deleting.teams.length > 0);
      clearToken();
      clearPendingInvite();
      window.location.replace("/login");
      return;
    } catch (e) {
      // 혼자 남은 팀이 있으면 이름을 보여주고 한 번 더 확인받는다.
      if (e.code === "TEAM_DELETION_CONFIRM_REQUIRED") setDeleting({ teams: e.teamsToDelete });
      else setDeleteError(e.message);
    }
    setSubmittingDelete(false);
  }

  function result(value) {
    if (value.error) {
      return (
        <p className="error" role="alert">
          {value.error}
        </p>
      );
    }
    return value.done ? (
      <p className="hint" role="status">
        {value.done}
      </p>
    ) : null;
  }

  return (
    <>
      <Topbar key={me?.name} />
      <main className="page settings-page">
        <div className="page-title">
          <h1>계정 설정</h1>
        </div>
        {loadError && (
          <div className="banner load-error" role="alert">
            계정 정보를 불러오지 못했습니다. {loadError}{" "}
            <button type="button" className="btn small" onClick={load}>
              다시 불러오기
            </button>
          </div>
        )}
        {!me && !loadError && <p className="muted">불러오는 중입니다.</p>}
        {me && (
          <div className="stack">
            <form className="box" onSubmit={handleName} noValidate>
              <h2>내 이름</h2>
              <div className="field">
                <label htmlFor="a-name">이름(닉네임)</label>
                <input id="a-name" type="text" maxLength={20} value={name} onChange={(e) => setName(e.target.value)} />
              </div>
              <div className="field">
                <label htmlFor="a-email">이메일</label>
                <input id="a-email" type="email" value={me.email} readOnly />
                <span className="hint">이메일은 바꿀 수 없습니다.</span>
              </div>
              {result(nameResult)}
              <button type="submit" className="btn primary" disabled={savingName}>
                이름 저장
              </button>
            </form>

            <form className="box" method="post" onSubmit={handlePassword} noValidate>
              <h2>비밀번호 변경</h2>
              <div className="field">
                <label htmlFor="p-current">현재 비밀번호</label>
                <input id="p-current" type="password" autoComplete="current-password" value={current} onChange={(e) => setCurrent(e.target.value)} />
              </div>
              <div className="field">
                <label htmlFor="p-next">새 비밀번호</label>
                <input id="p-next" type="password" autoComplete="new-password" value={next} onChange={(e) => setNext(e.target.value)} />
                <span className="hint">8자 이상 (영문 72자, 한글 24자 이하). 현재 비밀번호를 5회 틀리면 15분 동안 로그인도 막힙니다.</span>
              </div>
              {result(passwordResult)}
              <button type="submit" className="btn primary" disabled={savingPassword}>
                비밀번호 변경
              </button>
            </form>

            <section className="box">
              <h2>계정 삭제</h2>
              <p className="muted settings-note">삭제한 계정은 되돌릴 수 없습니다.</p>
              <button type="button" className="btn danger" onClick={() => { setDeleting({ teams: [] }); setDeleteError(""); }}>
                계정 삭제
              </button>
            </section>
          </div>
        )}
      </main>

      {deleting && (
        <>
          <div className="overlay confirm-overlay" onClick={() => !submittingDelete && setDeleting(null)} />
          <div className="modal" role="dialog" aria-modal="true" aria-label="계정 삭제 확인">
            <h2>계정을 삭제할까요?</h2>
            {deleting.teams.length === 0 ? (
              <p>
                모든 팀에서 탈퇴됩니다. 팀장인 팀은 가장 먼저 참여한 팀원에게 넘어가고, 혼자인 팀은 삭제됩니다. 만든 업무는 남고
                만든 사람은 “(탈퇴한 팀원)”으로 표시됩니다.
              </p>
            ) : (
              <p className="warn-text">
                다음 팀과 모든 업무가 영구 삭제됩니다: {deleting.teams.map((team) => team.name).join(", ")}
              </p>
            )}
            {deleteError && (
              <p className="error" role="alert">
                {deleteError}
              </p>
            )}
            <div className="actions">
              <button type="button" className="btn" onClick={() => setDeleting(null)} disabled={submittingDelete} autoFocus>
                취소
              </button>
              <button type="button" className="btn danger solid" onClick={handleDelete} disabled={submittingDelete}>
                {deleting.teams.length === 0 ? "계정 삭제" : "팀까지 삭제"}
              </button>
            </div>
          </div>
        </>
      )}
    </>
  );
}
