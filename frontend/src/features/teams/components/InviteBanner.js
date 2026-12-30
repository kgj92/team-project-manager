"use client";

import { useEffect, useState } from "react";
import { getPendingInvite } from "@/lib/invite";
import { checkInvite } from "../api";

export default function InviteBanner() {
  const [message, setMessage] = useState(null); // { teamName } | { error }

  useEffect(() => {
    const token = getPendingInvite();
    if (!token) return;
    checkInvite(token)
      .then((data) => setMessage({ teamName: data.teamName }))
      .catch((error) => setMessage({ error: error.message }));
  }, []);

  if (!message) return null;
  return (
    <div className="banner">
      {message.error ? (
        message.error
      ) : (
        <>
          <b>{message.teamName}</b> 팀에 초대되었습니다. 가입하거나 로그인하면 코드 입력 없이 바로 참여합니다.
        </>
      )}
    </div>
  );
}
