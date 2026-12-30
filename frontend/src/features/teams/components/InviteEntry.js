"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { setPendingInvite } from "@/lib/invite";
import { getToken } from "@/lib/token";
import { goAfterAuth } from "../afterAuth";
import { checkInvite } from "../api";

export default function InviteEntry({ token }) {
  const router = useRouter();
  const [teamName, setTeamName] = useState("");
  const [error, setError] = useState(null); // ApiError

  useEffect(() => {
    checkInvite(token)
      .then((data) => {
        setPendingInvite(token);
        // 로그인 상태면 확인 없이 참여한다.
        if (getToken()) goAfterAuth(router);
        else setTeamName(data.teamName);
      })
      .catch(setError);
  }, [token, router]);

  return (
    <div className="auth-wrap">
      <div className="auth-card">
        <div className="brand">팀플랜</div>
        {error ? (
          <>
            <h1>초대 링크를 열 수 없습니다</h1>
            <p className="error" role="alert">
              {error.message}
            </p>
            <div className="auth-links">
              <Link href="/login" className="btn link">
                로그인 화면으로
              </Link>
            </div>
          </>
        ) : teamName ? (
          <>
            <h1>{teamName} 팀에 초대되었습니다</h1>
            <div className="invite-preview">
              <Link href="/signup" className="btn primary">
                가입하고 참여
              </Link>
              <Link href="/login" className="btn">
                로그인하고 참여
              </Link>
            </div>
          </>
        ) : (
          <p className="muted">초대 링크를 확인하는 중입니다.</p>
        )}
      </div>
    </div>
  );
}
