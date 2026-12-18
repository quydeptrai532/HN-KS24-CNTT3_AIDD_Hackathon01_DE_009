async function parseResponse(res) {
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function fetchHealth() {
  return parseResponse(await fetch("/api/health"));
}

export async function fetchMaterials() {
  return parseResponse(await fetch("/api/materials"));
}

export async function fetchRequests({ status = "" } = {}) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  const query = params.toString();
  return parseResponse(await fetch(`/api/requests${query ? `?${query}` : ""}`));
}

export async function createRequest(payload) {
  return parseResponse(
    await fetch("/api/requests", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}
