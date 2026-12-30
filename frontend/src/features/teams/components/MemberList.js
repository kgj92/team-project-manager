"use client";

import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import TeamFrame from "@/components/TeamFrame";
import { fetchMe } from "@/features/auth/api";
import { fetchMembers } from "@/features/tasks/api";
import { avatarColor } from "@/features/tasks/format";
import { changeLeader, leaveTeam, reissueInvite, removeMember } from "../api";
import InvitePopover from "./InvitePopover";

const joinedDate = new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", dateStyle: "medium" });

export default function MemberList({ teamId }) {
  const router = useRouter();
  const [members, setMembers] = useState(null);
  const [myId, setMyId] = useState(null);
  const [loadError, setLoadError] = useState("");
  // null | { type: "kick" | "delegate" | "reissue" | "leave" | "removed", member?, deleteTeam? }
  const [confirm, setConfirm] = useState(null);
  const [actionError, setActionError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  // 팀장이나 초대 값이 바뀌면 팀 틀과 초대 정보를 다시 불러온다.
  const [version, setVersion] = useState(0);

  const load = useCallback(async () => {
    setLoadError("");
    try {
      const [me, data] = await Promise.all([fetchMe(), fetchMembers(teamId)]);
      setMyId(me.userId);
      setMembers(data.members);
    } catch (e) {
      if (e.code === "NOT_A_MEMBER" || e.code === "TEAM_NOT_FOUND") setMembers(null);
      setLoadError(e.message);
    }
  }, [teamId]);

  useEffect(() => {
    load();
  }, [load]);

  const isLeader = members?.some((member) => member.userId === myId && member.role === "LEADER");

  function open(next) {
    setActionError("");
    setConfirm(next);
  }

  async function run() {
    if (submitting) return;
    setSubmitting(true);
    setActionError("");
    const { type, member, deleteTeam } = confirm;
    try {
      if (type === "leave") {
        await leaveTeam(teamId, deleteTeam);
        router.replace("/teams");
        return;
      }
      if (type === "kick") await removeMember(teamId, member.userId);
      if (type === "delegate") await changeLeader(teamId, member.userId);
      if (type === "reissue") await reissueInvite(teamId);
      // 내보낸 뒤에는 초대 코드 재발급을 안내한다.
      setConfirm(type === "kick" ? { type: "removed", member } : null);
      setVersion((value) => value + 1);
      load();
    } catch (e) {
      // 혼자 남았으면 팀이 삭제된다는 것을 한 번 더 확인받는다.
      if (e.code === "TEAM_DELETION_CONFIRM_REQUIRED") setConfirm({ type: "leave", deleteTeam: true });
      else {
        setActionError(e.unknownResult ? `처리 여부를 확인하지 못했습니다. ${e.message}` : e.message);
        load();
      }
    }
    setSubmitting(false);
  }

  const dialog = confirm && {
    kick: ["팀에서 내보낼까요?", `${confirm.member?.name}님은 이 팀에 접근할 수 없게 되고, 담당 업무의 담당자에서 빠집니다.`, "내보내기"],
    delegate: ["팀장을 넘길까요?", `${confirm.member?.name}님이 새 팀장이 되고, 나는 일반 팀원이 됩니다.`, "팀장 위임"],
    reissue: ["초대 코드를 재발급할까요?", "이전 링크와 코드는 즉시 무효가 됩니다. 이미 참여한 팀원에게는 영향이 없습니다.", "재발급"],
    removed: ["초대 코드를 재발급하세요", `${confirm.member?.name}님을 내보냈습니다. 기존 링크와 코드가 유효하면 다시 들어올 수 있습니다.`, "재발급"],
    leave: [
      "팀에서 탈퇴할까요?",
      confirm.deleteTeam
        ? "마지막 팀원입니다. 탈퇴하면 팀과 모든 업무가 영구 삭제됩니다."
        : "내 담당 업무는 담당자에서 빠집니다. 팀장이 나가면 가장 먼저 참여한 팀원에게 팀장이 넘어갑니다.",
      "탈퇴",
    ],
  }[confirm.type];

  return (
    <>
      <TeamFrame key={version} teamId={teamId} tab="members">
        {loadError && (
          <div className="banner load-error" role="alert">
            팀원 목록을 불러오지 못했습니다. {loadError}{" "}
            <button type="button" className="btn small" onClick={load}>
              다시 불러오기
            </button>
          </div>
        )}
        {!members && !loadError && <p className="muted">팀원 목록을 불러오는 중입니다.</p>}
        {members && (
          <div className="stack">
            <div className="box">
              <h2>팀원 {members.length}명</h2>
              {members.map((member) => (
                <div className="member-row" key={member.userId}>
                  <span className="avatar lg" style={{ background: avatarColor(member.userId) }} aria-hidden="true">
                    {Array.from(member.name)[0]}
                  </span>
                  <span className="name">
                    {member.name} {member.userId === myId && <span className="muted small">(나)</span>}
                  </span>
                  <span className={member.role === "LEADER" ? "badge leader" : "badge member"}>
                    {member.role === "LEADER" ? "팀장" : "팀원"}
                  </span>
                  <span className="muted small">{joinedDate.format(new Date(member.joinedAt))} 참여</span>
                  {isLeader && member.userId !== myId && (
                    <>
                      <button type="button" className="btn small" onClick={() => open({ type: "delegate", member })}>
                        팀장 위임
                      </button>
                      <button type="button" className="btn small danger" onClick={() => open({ type: "kick", member })}>
                        내보내기
                      </button>
                    </>
                  )}
                </div>
              ))}
            </div>
            <InvitePopover key={version} teamId={teamId} className="box" />
            <div className="box">
              {isLeader && (
                <button type="button" className="btn danger" onClick={() => open({ type: "reissue" })}>
                  초대 코드 재발급
                </button>
              )}{" "}
              <button type="button" className="btn danger" onClick={() => open({ type: "leave" })}>
                팀 탈퇴
              </button>
            </div>
          </div>
        )}
      </TeamFrame>

      {dialog && (
        <>
          <div className="overlay confirm-overlay" onClick={() => !submitting && setConfirm(null)} />
          <div
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-label={dialog[0]}
            onKeyDown={(e) => e.key === "Escape" && !submitting && setConfirm(null)}
          >
            <h2>{dialog[0]}</h2>
            <p className={confirm.deleteTeam ? "warn-text" : undefined}>{dialog[1]}</p>
            {actionError && (
              <p className="error" role="alert">
                {actionError}
              </p>
            )}
            <div className="actions">
              <button type="button" className="btn" onClick={() => setConfirm(null)} disabled={submitting} autoFocus>
                {confirm.type === "removed" ? "나중에" : "취소"}
              </button>
              <button
                type="button"
                className="btn danger solid"
                onClick={confirm.type === "removed" ? () => open({ type: "reissue" }) : run}
                disabled={submitting}
              >
                {dialog[2]}
              </button>
            </div>
          </div>
        </>
      )}
    </>
  );
}
