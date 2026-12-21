/**
 * Authenticated, zero-external-CDN WebRTC Screen Share Viewer for T.A.R.M.S.
 *
 * Security invariants:
 * - Contains ZERO embedded tokens, secrets, or session IDs.
 * - Requires owner/operator Bearer token entered at runtime for every /v1/webrtc/* request.
 * - Uses strict CSP, textContent-only DOM updates (no innerHTML XSS sinks), and clean teardown.
 */
export function renderWebRtcViewerHtml() {
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>T.A.R.M.S. — Authenticated WebRTC Viewer</title>
  <style>
    :root { color-scheme: dark; }
    body { margin: 0; font-family: system-ui, -apple-system, sans-serif; background: #0d1117; color: #e6edf3; }
    header { padding: 16px 24px; border-bottom: 1px solid #30363d; display: flex; justify-content: space-between; align-items: center; }
    main { max-width: 960px; margin: 24px auto; padding: 0 16px; display: grid; gap: 16px; }
    .card { background: #161b22; border: 1px solid #30363d; border-radius: 10px; padding: 16px; }
    label { display: block; font-size: 13px; color: #8b949e; margin-bottom: 6px; }
    input { width: 100%; box-sizing: border-box; padding: 10px; border-radius: 6px; border: 1px solid #30363d; background: #0d1117; color: #e6edf3; }
    .row { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 12px; }
    button { padding: 10px 16px; border-radius: 6px; border: 0; cursor: pointer; font-weight: 600; background: #238636; color: #fff; }
    button.secondary { background: #30363d; }
    button.danger { background: #da3633; }
    button:disabled { opacity: 0.5; cursor: not-allowed; }
    video { width: 100%; max-height: 70vh; background: #000; border-radius: 8px; }
    .badge { padding: 4px 10px; border-radius: 999px; font-size: 12px; background: #30363d; }
    pre { margin: 0; font-size: 12px; white-space: pre-wrap; color: #8b949e; max-height: 160px; overflow: auto; }
  </style>
</head>
<body>
  <header>
    <div><strong>T.A.R.M.S.</strong> Authenticated Screen Share Viewer</div>
    <span id="statusBadge" class="badge">DISCONNECTED</span>
  </header>
  <main>
    <section class="card">
      <label for="tokenInput">Bearer Access Token (entered manually; never stored)</label>
      <input id="tokenInput" type="password" autocomplete="off" placeholder="Paste authorized session Bearer token" />
      <label for="webrtcIdInput" style="margin-top:12px;">WebRTC Session ID (optional — auto-selects latest active session)</label>
      <input id="webrtcIdInput" type="text" autocomplete="off" placeholder="rtc_..." />
      <div class="row">
        <button id="connectBtn" type="button">Connect</button>
        <button id="disconnectBtn" type="button" class="danger" disabled>Disconnect</button>
      </div>
    </section>
    <section class="card">
      <video id="remoteVideo" autoplay playsinline muted></video>
      <p id="infoText" style="margin:8px 0 0; font-size:13px; color:#8b949e;">Waiting for authenticated connection to an owner-consented session.</p>
    </section>
    <section class="card">
      <pre id="eventLog"></pre>
    </section>
  </main>
  <script>
    (function () {
      let pc = null;
      let activeWebrtcId = '';
      let pollTimer = null;
      const seenCandidates = new Set();

      const statusBadge = document.getElementById('statusBadge');
      const tokenInput = document.getElementById('tokenInput');
      const webrtcIdInput = document.getElementById('webrtcIdInput');
      const connectBtn = document.getElementById('connectBtn');
      const disconnectBtn = document.getElementById('disconnectBtn');
      const remoteVideo = document.getElementById('remoteVideo');
      const infoText = document.getElementById('infoText');
      const eventLog = document.getElementById('eventLog');

      function log(msg) {
        const line = '[' + new Date().toISOString().slice(11, 19) + '] ' + msg + '\\n';
        eventLog.textContent = (line + eventLog.textContent).slice(0, 4000);
      }

      function setStatus(label) {
        statusBadge.textContent = label;
      }

      function authHeaders(token) {
        return {
          'Authorization': 'Bearer ' + token,
          'Content-Type': 'application/json',
        };
      }

      async function api(path, token, opts) {
        const res = await fetch(path, Object.assign({}, opts, { headers: authHeaders(token) }));
        const data = await res.json().catch(function () { return {}; });
        if (!res.ok) {
          throw new Error(data.message || data.code || ('HTTP ' + res.status));
        }
        return data;
      }

      async function cleanup(notifyServer, reason) {
        if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
        seenCandidates.clear();
        const token = tokenInput.value.trim();
        const idToClose = activeWebrtcId;
        activeWebrtcId = '';
        if (pc) {
          try { pc.close(); } catch (_) {}
          pc = null;
        }
        remoteVideo.srcObject = null;
        connectBtn.disabled = false;
        disconnectBtn.disabled = true;
        setStatus('DISCONNECTED');
        if (notifyServer && idToClose && token) {
          try {
            await api('/v1/webrtc/sessions/' + encodeURIComponent(idToClose) + '/close', token, {
              method: 'POST',
              body: JSON.stringify({ reason: reason || 'Viewer disconnected' }),
            });
          } catch (_) {}
        }
      }

      async function connect() {
        const token = tokenInput.value.trim();
        if (!token) {
          infoText.textContent = 'Bearer token is required.';
          return;
        }
        connectBtn.disabled = true;
        disconnectBtn.disabled = false;
        setStatus('AUTHENTICATING');

        try {
          let targetId = webrtcIdInput.value.trim();
          if (!targetId) {
            const list = await api('/v1/webrtc/sessions', token, { method: 'GET' });
            const active = (list.webrtcSessions || []).find(function (s) { return s.state !== 'CLOSED'; });
            if (!active) throw new Error('No active consented WebRTC screen-share session found.');
            targetId = active.webrtcId;
            webrtcIdInput.value = targetId;
          }

          const detail = await api('/v1/webrtc/sessions/' + encodeURIComponent(targetId), token, { method: 'GET' });
          const session = detail.webrtcSession || {};
          if (!session.offerSdp || session.offerSdp.indexOf('v=0') === -1) {
            throw new Error('Session does not have a valid SDP offer yet.');
          }
          activeWebrtcId = targetId;

          const iceServers = ((detail.iceConfig && detail.iceConfig.iceServers) || []).map(function (s) {
            const cfg = { urls: s.urls };
            if (s.username) cfg.username = s.username;
            if (s.credential) cfg.credential = s.credential;
            return cfg;
          });

          const turnReady = Boolean(detail.iceConfig && detail.iceConfig.turnConfigured);
          infoText.textContent = turnReady
            ? 'TURN relay configured (works across strict NAT/mobile networks).'
            : 'STUN-only mode (no TURN configured; symmetric NAT/carrier networks may block direct video).';
          log('Loaded session ' + targetId + ' (TURN=' + turnReady + ').');

          pc = new RTCPeerConnection({ iceServers: iceServers });
          pc.ontrack = function (ev) {
            if (ev.streams && ev.streams[0]) {
              remoteVideo.srcObject = ev.streams[0];
              log('Receiving live video track.');
            }
          };
          pc.onconnectionstatechange = function () {
            if (!pc) return;
            const st = pc.connectionState.toUpperCase();
            setStatus(st);
            log('Peer state: ' + st);
            if (st === 'FAILED' || st === 'CLOSED') {
              cleanup(false, 'Peer state ' + st);
            }
          };
          pc.onicecandidate = async function (ev) {
            if (!ev.candidate || !activeWebrtcId) return;
            try {
              await api('/v1/webrtc/sessions/' + encodeURIComponent(activeWebrtcId) + '/ice', token, {
                method: 'POST',
                body: JSON.stringify({
                  senderRole: 'VIEWER',
                  candidate: {
                    sdpMid: ev.candidate.sdpMid || '0',
                    sdpMLineIndex: ev.candidate.sdpMLineIndex || 0,
                    candidate: ev.candidate.candidate,
                  },
                }),
              });
            } catch (e) {
              log('Failed to send ICE candidate: ' + e.message);
            }
          };

          await pc.setRemoteDescription({ type: 'offer', sdp: session.offerSdp });
          const answer = await pc.createAnswer();
          await pc.setLocalDescription(answer);
          await api('/v1/webrtc/sessions/' + encodeURIComponent(activeWebrtcId) + '/answer', token, {
            method: 'POST',
            body: JSON.stringify({ answerSdp: answer.sdp }),
          });
          setStatus('NEGOTIATING');
          log('Sent SDP answer.');

          const applyCandidates = async function (items) {
            for (const item of items || []) {
              if (!item || !item.candidateId || seenCandidates.has(item.candidateId)) continue;
              if (String(item.senderRole || '').toUpperCase() !== 'DEVICE') continue;
              if (!item.candidate || !item.candidate.candidate) continue;
              seenCandidates.add(item.candidateId);
              try {
                await pc.addIceCandidate(item.candidate);
              } catch (e) {
                log('Ignored ICE candidate error: ' + e.message);
              }
            }
          };

          await applyCandidates(detail.iceCandidates);
          pollTimer = setInterval(async function () {
            if (!activeWebrtcId || !pc) return;
            try {
              const snap = await api('/v1/webrtc/sessions/' + encodeURIComponent(activeWebrtcId), token, { method: 'GET' });
              if (!snap.webrtcSession || snap.webrtcSession.state === 'CLOSED') {
                log('Session closed by device or expired.');
                await cleanup(false, 'Session closed');
                return;
              }
              await applyCandidates(snap.iceCandidates);
            } catch (e) {
              log('Poll error: ' + e.message);
            }
          }, 1500);
        } catch (err) {
          infoText.textContent = err.message || 'Connection failed.';
          log('ERROR: ' + (err.message || err));
          await cleanup(false, err.message);
        }
      }

      connectBtn.addEventListener('click', connect);
      disconnectBtn.addEventListener('click', function () {
        cleanup(true, 'Stopped by authenticated viewer');
      });
      window.addEventListener('beforeunload', function () {
        cleanup(true, 'Viewer window closed');
      });
    })();
  </script>
</body>
</html>`;
}
