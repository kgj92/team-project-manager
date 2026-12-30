"use client";

import { useEffect, useState } from "react";
import { fetchInvite } from "../api";

// 상단 [초대] 팝오버와 팀원 탭의 상자에서 함께 쓴다.
export default function InvitePopover({ teamId, className = "menu popover" }) {
  const [invite, setInvite] = useState(null);
  const [error, setError] = useState("");
  const [copied, setCopied] = useState("");

  useEffect(() => {
    fetchInvite(teamId)
      .then(setInvite)
      .catch((e) => setError(e.message));
  }, [teamId]);

  async function copy(text, label) {
    try {
      await navigator.clipboard.writeText(text);
      setCopied(`${label}를 복사했습니다.`);
    } catch {
      setCopied("복사하지 못했습니다. 직접 선택해 복사해 주세요.");
    }
  }

  const link = invite && `${window.location.origin}/invite/${invite.inviteToken}`;

  return (
    <div className={className}>
      <p style={{ fontWeight: 700, marginBottom: 8 }}>초대 링크·코드</p>
      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}
      {!invite && !error && <p className="hint">불러오는 중입니다.</p>}
      {invite && (
        <>
          <div className="invite-line">
            <code>{link}</code>
            <button type="button" className="btn small" onClick={() => copy(link, "초대 링크")}>
              링크 복사
            </button>
          </div>
          <div className="invite-line">
            <code className="code-big">{invite.inviteCode}</code>
            <button type="button" className="btn small" onClick={() => copy(invite.inviteCode, "초대 코드")}>
              코드 복사
            </button>
          </div>
          <p className="hint" role="status">
            {copied || "링크나 코드가 있으면 누구나 바로 참여합니다."}
          </p>
        </>
      )}
    </div>
  );
}
