"use client";

import { useState } from "react";
import Link from "next/link";
import { requestPasswordReset } from "../api";

export default function ForgotForm() {
  const [email, setEmail] = useState("");
  const [error, setError] = useState("");
  const [sent, setSent] = useState("");
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setSubmitting(true);
    setError("");
    try {
      const data = await requestPasswordReset(email);
      setSent(data.message);
    } catch (e) {
      setError(e.fieldErrors?.[0]?.message || e.message);
    }
    setSubmitting(false);
  }

  return (
    <div className="auth-wrap">
      <form className="auth-card" onSubmit={handleSubmit} noValidate>
        <div className="brand">팀플랜</div>
        <h1>비밀번호 재설정</h1>
        {sent ? (
          <div className="banner" role="status">
            {sent}
          </div>
        ) : (
          <>
            <div className="field">
              <label htmlFor="f-email">이메일</label>
              <input id="f-email" type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} />
            </div>
            {error && (
              <p className="error" role="alert">
                {error}
              </p>
            )}
            <button type="submit" className="btn primary block" disabled={submitting}>
              메일 보내기
            </button>
          </>
        )}
        <div className="auth-links">
          <Link href="/login" className="btn link">
            로그인 화면으로
          </Link>
        </div>
      </form>
    </div>
  );
}
