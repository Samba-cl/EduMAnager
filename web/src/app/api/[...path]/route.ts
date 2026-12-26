import { NextRequest } from "next/server";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

async function proxy(request: NextRequest): Promise<Response> {
  const apiBase = process.env.EDU_JAVA_API_URL?.replace(/\/+$/, "") || "http://localhost:8080";
  const path = request.nextUrl.pathname.replace(/^\/api\/?/, "");
  const target = `${apiBase}/api/${path}${request.nextUrl.search}`;
  const headers = new Headers(request.headers);
  ["host", "connection", "content-length", "accept-encoding", "origin", "referer"].forEach((header) => headers.delete(header));

  const method = request.method.toUpperCase();
  const body = ["GET", "HEAD", "OPTIONS"].includes(method) ? undefined : await request.arrayBuffer();
  const upstream = await fetch(target, {
    method,
    headers,
    body,
    cache: "no-store",
    redirect: "manual",
  });

  const responseHeaders = new Headers(upstream.headers);
  ["connection", "content-encoding", "content-length", "transfer-encoding"].forEach((header) => {
    responseHeaders.delete(header);
  });
  return new Response(upstream.body, {
    status: upstream.status,
    statusText: upstream.statusText,
    headers: responseHeaders,
  });
}

export const GET = proxy;
export const POST = proxy;
export const PUT = proxy;
export const PATCH = proxy;
export const DELETE = proxy;
export const OPTIONS = proxy;

export function HEAD(request: NextRequest): Promise<Response> {
  return proxy(request);
}
