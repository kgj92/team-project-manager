/** @type {import('next').NextConfig} */
const nextConfig = {
  // 브라우저는 3000번만 호출하고, /api/* 요청은 백엔드(8080)로 넘긴다. (docs/architecture.md 8.2)
  async rewrites() {
    return [
      {
        source: "/api/:path*",
        destination: "http://127.0.0.1:8080/api/:path*",
      },
    ];
  },
};

export default nextConfig;
