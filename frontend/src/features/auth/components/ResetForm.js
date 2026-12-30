"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { clearToken } from "@/lib/token";
import { confirmPasswordReset } from "../api";

export default function ResetForm({ token }) {
  const router = useRouter();
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [expired, setExpired] = useState(!token);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setSubmitting(true);
    setError("");
    try {
      await confirmPasswordReset(token, password);
      // 이전 토큰은 거부되므로 지우고 로그인 화면으로 보낸다.
      clearToken();
      router.replace("/login");
    } catch (e) {
      if (e.code === "RESET_TOKEN_INVALID") setExpired(true);
      setError(e.fieldErrors?.[0]?.message || e.message);
      setSubmitting(false);
    }
  }

  return (
    <div className="auth-wrap">
      <form className="auth-card" method="post" onSubmit={handleSubmit} noValidate>
        <div className="brand">팀플랜</div>
        <h1>새 비밀번호</h1>
        {expired ? (
          <>
            <p className="error" role="alert">
              {error || "재설정 링크가 올바르지 않습니다."}
            </p>
            <Link href="/forgot" className="btn primary">
              다시 요청
            </Link>
          </>
        ) : (
          <>
            <div className="field">
              <label htmlFor="r-pw">새 비밀번호</label>
              <input id="r-pw" type="password" autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} />
              <span className="hint">8자 이상 (영문 72자, 한글 24자 이하)</span>
            </div>
            {error && (
              <p className="error" role="alert">
                {error}
              </p>
            )}
            <button type="submit" className="btn primary block" disabled={submitting}>
              변경
            </button>
          </>
        )}
      </form>
    </div>
  );
}
