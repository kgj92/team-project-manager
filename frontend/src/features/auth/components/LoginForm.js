"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { goAfterAuth } from "@/features/teams/afterAuth";
import InviteBanner from "@/features/teams/components/InviteBanner";
import { setToken } from "@/lib/token";
import { login } from "../api";

export default function LoginForm() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setSubmitting(true);
    setError("");
    try {
      const data = await login({ email, password });
      setToken(data.accessToken);
      await goAfterAuth(router);
    } catch (e) {
      setError(e.fieldErrors?.[0]?.message || e.message);
      setSubmitting(false);
    }
  }

  return (
    <div className="auth-wrap">
      <form className="auth-card" method="post" onSubmit={handleSubmit} noValidate>
        <div className="brand">팀플랜</div>
        <h1>로그인</h1>
        <InviteBanner />
        <div className="field">
          <label htmlFor="l-email">이메일</label>
          <input id="l-email" type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="l-pw">비밀번호</label>
          <input id="l-pw" type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />
        </div>
        {error && (
          <p className="error" role="alert">
            {error}
          </p>
        )}
        <button type="submit" className="btn primary block" disabled={submitting}>
          로그인
        </button>
        <div className="auth-links">
          <Link href="/forgot" className="btn link">
            비밀번호를 잊었나요?
          </Link>
        </div>
        <div className="auth-links">
          <span className="muted">처음이신가요?</span>
          <Link href="/signup" className="btn link">
            가입하기
          </Link>
        </div>
      </form>
    </div>
  );
}
