"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { createTask, deleteTask, fetchMembers, fetchTask, updateTask } from "../api";
import { COLUMNS } from "../columns";

const MIN_DUE_DATE = "2000-01-01";
const MAX_DUE_DATE = "2099-12-31";

const createdDate = new Intl.DateTimeFormat("en-US", { timeZone: "Asia/Seoul", month: "numeric", day: "numeric" });

// taskId가 null이면 등록, 아니면 상세·수정이다. 상태는 고르는 즉시 저장하고 [저장]은 나머지만 저장한다.
export default function TaskPanel({ teamId, taskId, statusBusy, onChangeStatus, onClose, onSaved, onDeleted, onGone, onUnknownResult }) {
  const isNew = taskId === null;
  const [detail, setDetail] = useState(null);
  const [detailError, setDetailError] = useState("");
  const [status, setStatus] = useState("");
  const [statusError, setStatusError] = useState("");
  const [confirming, setConfirming] = useState(false);
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [dueDate, setDueDate] = useState("");
  const [assigneeIds, setAssigneeIds] = useState([]);
  const [members, setMembers] = useState(null);
  const [membersError, setMembersError] = useState("");
  const [errors, setErrors] = useState({});
  const [saving, setSaving] = useState(false);
  // 상태가 화면에 반영되기 전의 연속 제출까지 막는다.
  const savingRef = useRef(false);
  const dueRef = useRef(null);

  const loadMembers = useCallback(async () => {
    setMembersError("");
    try {
      const data = await fetchMembers(teamId);
      setMembers(data.members);
      // 팀을 떠난 사람은 선택에서 뺀다.
      const memberIds = data.members.map((member) => member.userId);
      setAssigneeIds((ids) => ids.filter((id) => memberIds.includes(id)));
    } catch (error) {
      setMembersError(error.message);
    }
  }, [teamId]);

  useEffect(() => {
    loadMembers();
  }, [loadMembers]);

  const loadDetail = useCallback(async () => {
    setDetailError("");
    try {
      const data = await fetchTask(teamId, taskId);
      setDetail(data);
      setStatus(data.status);
      setTitle(data.title);
      setDescription(data.description);
      setDueDate(data.dueDate ?? "");
      setAssigneeIds(data.assignees.map((assignee) => assignee.userId));
    } catch (error) {
      if (error.code === "TASK_NOT_FOUND") onGone(error.message);
      else setDetailError(error.message);
    }
  }, [teamId, taskId, onGone]);

  useEffect(() => {
    if (!isNew) loadDetail();
  }, [isNew, loadDetail]);

  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key !== "Escape" || savingRef.current) return;
      if (confirming) setConfirming(false);
      else onClose();
    }
    document.addEventListener("keydown", handleKeyDown);
    return () => document.removeEventListener("keydown", handleKeyDown);
  }, [onClose, confirming]);

  async function handleStatusChange(next) {
    const previous = status;
    setStatus(next);
    setStatusError("");
    const error = await onChangeStatus(taskId, next, detail.title);
    if (!error) return;
    if (error.code === "TASK_NOT_FOUND") {
      onGone(error.message);
      return;
    }
    setStatus(previous);
    setStatusError(error.message);
    if (error.unknownResult) loadDetail(); // 서버의 실제 상태를 다시 보여준다.
  }

  async function handleDelete() {
    if (savingRef.current) return;
    savingRef.current = true;
    setSaving(true);
    try {
      await deleteTask(teamId, taskId);
      onDeleted(taskId);
    } catch (error) {
      if (error.code === "TASK_NOT_FOUND") {
        onGone(error.message);
        return;
      }
      if (error.unknownResult) onUnknownResult();
      setErrors({
        form: error.unknownResult ? "삭제 여부를 확인하지 못했습니다. 업무 목록을 확인해 주세요." : error.message,
      });
      setConfirming(false);
      savingRef.current = false;
      setSaving(false);
    }
  }

  function toggleAssignee(userId) {
    setAssigneeIds((ids) => (ids.includes(userId) ? ids.filter((id) => id !== userId) : [...ids, userId]));
  }

  function validate() {
    const result = {};
    if (!title.trim()) result.title = "제목을 입력해 주세요.";
    // 날짜를 일부만 입력하면 값이 빈 문자열이 되므로, 마감일 없이 저장되지 않게 확인한다.
    const incomplete = dueRef.current.validity.badInput;
    if (incomplete || (dueDate && (dueDate.length !== 10 || dueDate < MIN_DUE_DATE || dueDate > MAX_DUE_DATE))) {
      result.dueDate = "마감일은 2000-01-01부터 2099-12-31 사이의 날짜로 입력해 주세요.";
    }
    return result;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (savingRef.current || statusBusy || (!isNew && !detail)) return;

    const invalid = validate();
    setErrors(invalid);
    if (Object.keys(invalid).length > 0) return;

    savingRef.current = true;
    setSaving(true);
    try {
      const input = {
        title: title.trim(),
        description,
        dueDate: dueDate || null,
        assigneeUserIds: assigneeIds,
      };
      if (isNew) await createTask(teamId, input);
      else await updateTask(teamId, taskId, input);
      onSaved(isNew ? "업무를 등록했습니다" : "저장했습니다");
    } catch (error) {
      if (error.code === "TASK_NOT_FOUND") {
        onGone(error.message);
        return;
      }
      const next = {};
      for (const fieldError of error.fieldErrors || []) {
        next[fieldError.field] = fieldError.message;
      }
      if (error.unknownResult) {
        next.form = `${isNew ? "등록" : "저장"} 여부를 확인하지 못했습니다. 업무 목록을 확인한 뒤 다시 시도해 주세요.`;
        onUnknownResult();
      } else {
        next.form = error.message;
      }
      setErrors(next);
      if (error.code === "ASSIGNEE_NOT_MEMBER") loadMembers();
      savingRef.current = false;
      setSaving(false);
    }
  }

  const errorText = (name) =>
    errors[name] && (
      <span className="error" role="alert">
        {errors[name]}
      </span>
    );

  const busy = saving || statusBusy;
  // 상세 내용을 받기 전에는 빈 폼을 보여주지 않는다.
  const ready = isNew || detail !== null;

  return (
    <>
      <div className="overlay" onClick={() => !savingRef.current && onClose()} />
      <aside className="side-panel" role="dialog" aria-label={isNew ? "업무 추가" : "업무 상세"}>
        {!ready ? (
          <>
            <h2>업무 상세</h2>
            {detailError ? (
              <p className="error" role="alert">
                업무를 불러오지 못했습니다. {detailError}{" "}
                <button type="button" className="btn link" onClick={loadDetail}>
                  다시 불러오기
                </button>
              </p>
            ) : (
              <p className="muted">업무를 불러오는 중입니다.</p>
            )}
            <div className="panel-actions">
              <div />
              <button type="button" className="btn" onClick={onClose}>
                닫기
              </button>
            </div>
          </>
        ) : (
        <form onSubmit={handleSubmit} noValidate>
          <h2>{isNew ? "업무 추가" : "업무 상세"}</h2>
          {!isNew && (
            <div className="meta-box">
              만든 사람: {detail.createdBy.name ?? "(탈퇴한 팀원)"} · {createdDate.format(new Date(detail.createdAt))} 생성
            </div>
          )}
          <div className="field">
            <label htmlFor="t-title">제목 (필수)</label>
            <input id="t-title" type="text" maxLength={100} autoFocus value={title} onChange={(e) => { setTitle(e.target.value); setErrors((prev) => ({ ...prev, title: undefined })); }} />
            {errorText("title")}
          </div>
          <div className="field">
            <label htmlFor="t-desc">설명</label>
            <textarea id="t-desc" maxLength={2000} value={description} onChange={(e) => setDescription(e.target.value)} />
            {errorText("description")}
          </div>
          <div className="field">
            <label htmlFor="t-due">마감일</label>
            <input
              id="t-due"
              type="date"
              ref={dueRef}
              min={MIN_DUE_DATE}
              max={MAX_DUE_DATE}
              value={dueDate}
              onChange={(e) => setDueDate(e.target.value)}
            />
            <span className="hint">날짜만 입력합니다. 지난 날짜도 입력할 수 있습니다.</span>
            {errorText("dueDate")}
          </div>
          <fieldset className="field assign-field">
            <legend>담당자 (여러 명 선택 가능)</legend>
            {membersError ? (
              <span className="error" role="alert">
                팀원 목록을 불러오지 못했습니다. {membersError}{" "}
                <button type="button" className="btn link" onClick={loadMembers}>
                  다시 불러오기
                </button>
              </span>
            ) : members === null ? (
              <span className="hint">팀원 목록을 불러오는 중입니다.</span>
            ) : (
              <div className="assign-list">
                {members.map((member) => (
                  <label key={member.userId}>
                    <input type="checkbox" checked={assigneeIds.includes(member.userId)} onChange={() => toggleAssignee(member.userId)} />{" "}
                    {member.name}
                  </label>
                ))}
              </div>
            )}
            <span className="hint">선택하지 않으면 미배정입니다.</span>
            {errorText("assigneeUserIds")}
          </fieldset>
          {!isNew && (
            <div className="field">
              <label htmlFor="t-status">상태</label>
              <select id="t-status" value={status} disabled={busy} onChange={(e) => handleStatusChange(e.target.value)}>
                {COLUMNS.map((column) => (
                  <option key={column.status} value={column.status}>
                    {column.label}
                  </option>
                ))}
              </select>
              <span className="hint">상태는 선택하면 바로 저장됩니다.</span>
              {statusError && (
                <span className="error" role="alert">
                  {statusError}
                </span>
              )}
            </div>
          )}
          {errors.form && (
            <p className="error" role="alert">
              {errors.form}
            </p>
          )}
          <div className="panel-actions">
            <div>
              {!isNew && (
                <button type="button" className="btn danger" onClick={() => setConfirming(true)} disabled={busy}>
                  삭제
                </button>
              )}
            </div>
            <div className="actions">
              <button type="button" className="btn" onClick={onClose} disabled={saving}>
                닫기
              </button>
              <button type="submit" className="btn primary" disabled={busy}>
                {saving ? "저장 중…" : "저장"}
              </button>
            </div>
          </div>
        </form>
        )}
      </aside>
      {confirming && (
        <>
          <div className="overlay confirm-overlay" onClick={() => !savingRef.current && setConfirming(false)} />
          <div className="modal" role="dialog" aria-modal="true" aria-label="업무 삭제 확인">
            <h2>업무를 삭제할까요?</h2>
            <p>삭제하면 복구할 수 없습니다.</p>
            <div className="actions">
              <button type="button" className="btn" onClick={() => setConfirming(false)} disabled={saving} autoFocus>
                취소
              </button>
              <button type="button" className="btn danger solid" onClick={handleDelete} disabled={saving}>
                {saving ? "삭제 중…" : "삭제"}
              </button>
            </div>
          </div>
        </>
      )}
    </>
  );
}
