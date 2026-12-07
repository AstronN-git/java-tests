import { NextResponse, type NextRequest } from "next/server";
import { accessCookie, authApi, authCookieOptions, refreshCookie } from "./lib/auth";

function readClaims(token: string | undefined) {
  const payload = token?.split(".")[1];
  if (!payload) return null;

  try {
    const { sub, exp } = JSON.parse(Buffer.from(payload, "base64url").toString("utf8"));
    return typeof sub === "string" && typeof exp === "number" && Number.isFinite(exp)
      ? { subject: sub, expiresAt: exp }
      : null;
  } catch {
    return null;
  }
}

export async function proxy(request: NextRequest) {
  const refreshToken = request.cookies.get(refreshCookie)?.value;
  const refresh = readClaims(refreshToken);
  const now = Date.now() / 1000;
  if (!refreshToken || !refresh || refresh.expiresAt <= now) {
    return NextResponse.next();
  }

  const access = readClaims(request.cookies.get(accessCookie)?.value);
  if (access && access.subject === refresh.subject && access.expiresAt > now + 30) {
    return NextResponse.next();
  }

  try {
    // The local claims only decide when to refresh. Spring verifies both JWTs.
    const token = await authApi().refresh({ refreshRequest: { refreshToken } });
    request.cookies.set(accessCookie, token.accessToken);
    const response = NextResponse.next({ request: { headers: new Headers(request.headers) } });
    response.cookies.set(accessCookie, token.accessToken, authCookieOptions(token.expiresIn));
    return response;
  } catch {
    return NextResponse.next();
  }
}

export const config = {
  matcher: "/((?!_next/static|_next/image|favicon.ico).*)",
};
