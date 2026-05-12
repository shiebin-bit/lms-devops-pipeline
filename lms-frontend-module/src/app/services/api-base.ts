export function gatewayBaseUrl(): string {
  const { protocol, hostname } = window.location;
  return `${protocol}//${hostname}:8600`;
}

