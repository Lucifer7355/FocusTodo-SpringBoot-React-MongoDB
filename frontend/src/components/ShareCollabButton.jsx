import { useState } from 'react';
import { collaborationApi } from '../api/collaborationApi';

export default function ShareCollabButton() {
  const [open, setOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [link, setLink] = useState('');
  const [copied, setCopied] = useState(false);

  const createLink = async () => {
    setLoading(true);
    setError(null);
    setCopied(false);
    try {
      const response = await collaborationApi.create({ seedFromPersonal: true });
      const sharePath = response.data.sharePath;
      const absolute = `${window.location.origin}${sharePath}`;
      setLink(absolute);
      setOpen(true);
    } catch (err) {
      setError(err.message || 'Failed to create collaboration link');
      setOpen(true);
    } finally {
      setLoading(false);
    }
  };

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(link);
      setCopied(true);
    } catch {
      setCopied(false);
    }
  };

  return (
    <>
      <button
        type="button"
        className="btn btn-primary"
        onClick={createLink}
        disabled={loading}
      >
        {loading ? 'Creating link…' : 'Share collaborate'}
      </button>

      {open ? (
        <div className="modal-backdrop" role="presentation" onClick={() => setOpen(false)}>
          <div
            className="panel modal-card"
            role="dialog"
            aria-modal="true"
            aria-label="Collaboration link"
            onClick={(e) => e.stopPropagation()}
          >
            <h2 style={{ marginTop: 0, fontFamily: 'var(--font-display)' }}>Collaboration link</h2>
            <p style={{ color: 'var(--ink-soft)', marginTop: 0 }}>
              Anyone with this link can edit the shared list in real time. No login required.
            </p>
            {error ? <div className="banner banner-error">{error}</div> : null}
            {link ? (
              <>
                <div className="field">
                  <label htmlFor="collab-link">Share URL</label>
                  <input id="collab-link" readOnly value={link} onFocus={(e) => e.target.select()} />
                </div>
                <div className="actions">
                  <button type="button" className="btn btn-primary" onClick={copy}>
                    {copied ? 'Copied' : 'Copy link'}
                  </button>
                  <a className="btn btn-ghost" href={link} target="_blank" rel="noreferrer">
                    Open
                  </a>
                  <button type="button" className="btn btn-ghost" onClick={() => setOpen(false)}>
                    Close
                  </button>
                </div>
              </>
            ) : null}
          </div>
        </div>
      ) : null}
    </>
  );
}
