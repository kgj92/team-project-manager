"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { goAfterAuth } from "@/features/teams/afterAuth";
import InviteBanner from "@/features/teams/components/InviteBanner";
import { setToken } from "@/lib/token";
import { signup } from "../api";

const EMPTY = { name: "", email: "", password: "", termsAccepted: false, privacyAccepted: false };

export default function SignupForm() {
  const router = useRouter();
  const [form, setForm] = useState(EMPTY);
  const [error, setError] = useState(null); // ApiError
  const [submitting, setSubmitting] = useState(false);

  function change(event) {
    const { name, type, value, checked } = event.target;
    setForm({ ...form, [name]: type === "checkbox" ? checked : value });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const data = await signup(form);
      setToken(data.accessToken);
      await goAfterAuth(router);
    } catch (e) {
      setError(e);
      setSubmitting(false);
    }
  }

  function fieldError(field) {
    const found = error?.fieldErrors?.find((item) => item.field === field);
    return (
      found && (
        <span className="error" role="alert">
          {found.message}
        </span>
      )
    );
  }

  return (
    <div className="auth-wrap">
      <form className="auth-card" method="post" onSubmit={handleSubmit} noValidate>
        <div className="brand">팀플랜</div>
        <h1>회원가입</h1>
        <InviteBanner />
        <div className="field">
          <label htmlFor="s-name">이름(닉네임)</label>
          <input id="s-name" name="name" type="text" autoComplete="nickname" value={form.name} onChange={change} />
          {fieldError("name")}
          <span className="hint">팀원들에게 이 이름으로 보입니다. 1~20자</span>
        </div>
        <div className="field">
          <label htmlFor="s-email">이메일</label>
          <input id="s-email" name="email" type="email" autoComplete="username" value={form.email} onChange={change} />
          {fieldError("email")}
          {error?.code === "EMAIL_TAKEN" && (
            <span className="error" role="alert">
              {error.message} <Link href="/login">로그인</Link> · <Link href="/forgot">비밀번호 재설정</Link>
            </span>
          )}
        </div>
        <div className="field">
          <label htmlFor="s-pw">비밀번호</label>
          <input id="s-pw" name="password" type="password" autoComplete="new-password" value={form.password} onChange={change} />
          <span className="hint">8자 이상 (영문 72자, 한글 24자 이하)</span>
          {fieldError("password")}
        </div>
        <label className="check">
          <input type="checkbox" name="termsAccepted" checked={form.termsAccepted} onChange={change} />
          [필수] 이용약관에 동의합니다
        </label>
        {fieldError("termsAccepted")}
        <label className="check">
          <input type="checkbox" name="privacyAccepted" checked={form.privacyAccepted} onChange={change} />
          [필수] 개인정보 수집·이용에 동의합니다
        </label>
        {fieldError("privacyAccepted")}
        {error && error.fieldErrors.length === 0 && error.code !== "EMAIL_TAKEN" && (
          <p className="error" role="alert">
            {error.message}
          </p>
        )}
        <button type="submit" className="btn primary block" disabled={submitting}>
          가입하기
        </button>
        <div className="auth-links">
          <span className="muted">이미 계정이 있나요?</span>
          <Link href="/login" className="btn link">
            로그인
          </Link>
        </div>
      </form>
    </div>
  );
}
