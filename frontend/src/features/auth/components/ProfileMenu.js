"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { avatarColor } from "@/features/tasks/format";
import { clearToken } from "@/lib/token";
import { fetchMe } from "../api";

export default function ProfileMenu() {
  const [me, setMe] = useState(null);
  const [open, setOpen] = useState(false);

  useEffect(() => {
    // 실패해도 로그아웃은 할 수 있게 메뉴는 남긴다. 401은 api 클라이언트가 로그인 화면으로 보낸다.
    fetchMe()
      .then(setMe)
      .catch(() => {});
  }, []);

  useEffect(() => {
    if (!open) return;
    function handlePointerDown(event) {
      if (!event.target.closest(".profile-wrap")) setOpen(false);
    }
    function handleKeyDown(event) {
      if (event.key === "Escape") setOpen(false);
    }
    document.addEventListener("pointerdown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("pointerdown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [open]);

  // 서버에 세션이 없으므로 토큰을 버리는 것이 로그아웃이다.
  function logout() {
    clearToken();
    window.location.replace("/login");
  }

  return (
    <div className="menu-wrap profile-wrap">
      <button type="button" className="btn small profile-button" aria-expanded={open} onClick={() => setOpen(!open)}>
        {me && (
          <span className="avatar" style={{ background: avatarColor(me.userId) }} aria-hidden="true">
            {Array.from(me.name)[0]}
          </span>
        )}
        {me?.name ?? "내 계정"} ▾
      </button>
      {open && (
        <div className="menu">
          {me && (
            <>
              <div className="profile-info">
                <b>{me.name}</b>
                <span className="muted small">{me.email}</span>
              </div>
              <div className="sep" />
            </>
          )}
          <Link href="/settings" className="menu-link">
            계정 설정
          </Link>
          <div className="sep" />
          <button type="button" onClick={logout}>
            로그아웃
          </button>
        </div>
      )}
    </div>
  );
}
