import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/useAuth';

const MAX_UPLOAD_BYTES = 5 * 1024 * 1024;

const getErrorMessage = (err: unknown, fallback: string) => err instanceof Error ? err.message : fallback;

export const UploadDashboard: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'paste' | 'file'>('paste');
  const [pasteContent, setPasteContent] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [dragActive, setDragActive] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const { token } = useAuth();
  const navigate = useNavigate();

  const handleTextSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!pasteContent.trim()) return;
    if (!token) {
      navigate('/login');
      return;
    }

    setError('');
    setLoading(true);

    try {
      const response = await fetch('/api/uploads/text', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify({ content: pasteContent })
      });

      if (!response.ok) {
        throw new Error('Failed to upload markdown content.');
      }

      const data = await response.json();
      navigate(`/jobs/${data.jobId}`);
    } catch (err) {
      setError(getErrorMessage(err, 'Something went wrong'));
    } finally {
      setLoading(false);
    }
  };

  const handleFileSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!file) return;
    if (!token) {
      navigate('/login');
      return;
    }

    setError('');
    setLoading(true);

    const formData = new FormData();
    formData.append('file', file);

    try {
      const response = await fetch('/api/uploads/file', {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${token}`
        },
        body: formData
      });

      if (!response.ok) {
        throw new Error('Failed to upload file.');
      }

      const data = await response.json();
      navigate(`/jobs/${data.jobId}`);
    } catch (err) {
      setError(getErrorMessage(err, 'Something went wrong'));
    } finally {
      setLoading(false);
    }
  };

  const handleDrag = (e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    if (e.type === "dragenter" || e.type === "dragover") {
      setDragActive(true);
    } else if (e.type === "dragleave") {
      setDragActive(false);
    }
  };

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);

    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      const droppedFile = e.dataTransfer.files[0];
      if (droppedFile.size > MAX_UPLOAD_BYTES) {
        setError('File must be 5MB or smaller');
      } else if (droppedFile.name.endsWith('.md') || droppedFile.type === 'text/markdown' || droppedFile.type === 'text/plain') {
        setFile(droppedFile);
        setError('');
      } else {
        setError('Only .md or plain text files are supported');
      }
    }
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      const selectedFile = e.target.files[0];
      if (selectedFile.size > MAX_UPLOAD_BYTES) {
        setError('File must be 5MB or smaller');
        setFile(null);
        return;
      }
      setFile(selectedFile);
      setError('');
    }
  };

  return (
    <div style={{ maxWidth: '800px', margin: '40px auto', padding: '0 20px' }}>
        <div style={{ textAlign: 'center', marginBottom: '40px' }}>
          <h1 style={{ fontSize: '38px', fontWeight: '800', marginBottom: '12px', letterSpacing: '-0.5px' }}>
            Synchronize AI Coding Session
          </h1>
          <p style={{ color: 'var(--text-secondary)', fontSize: '16px' }}>
            Upload your session's markdown or paste the chat text. Our 2-stage AI pipeline will extract what you must understand.
          </p>
        </div>

        {error && (
          <div style={{
            background: 'rgba(244, 63, 94, 0.1)',
            border: '1px solid var(--accent-high)',
            color: 'var(--accent-high)',
            padding: '16px',
            borderRadius: '8px',
            marginBottom: '24px'
          }}>
            {error}
          </div>
        )}

        <div className="glass-panel" style={{ padding: '30px' }}>
          <div style={{
            display: 'flex',
            borderBottom: '1px solid var(--border-color)',
            marginBottom: '24px',
            gap: '20px'
          }}>
            <button
              onClick={() => { setActiveTab('paste'); setError(''); }}
              style={{
                background: 'transparent',
                border: 'none',
                borderBottom: activeTab === 'paste' ? '2px solid var(--accent-medium)' : '2px solid transparent',
                color: activeTab === 'paste' ? 'var(--accent-medium)' : 'var(--text-secondary)',
                padding: '12px 20px',
                cursor: 'pointer',
                fontWeight: '600',
                fontSize: '16px',
                transition: 'all 0.2s'
              }}
            >
              📋 Paste Chat Content
            </button>
            <button
              onClick={() => { setActiveTab('file'); setError(''); }}
              style={{
                background: 'transparent',
                border: 'none',
                borderBottom: activeTab === 'file' ? '2px solid var(--accent-medium)' : '2px solid transparent',
                color: activeTab === 'file' ? 'var(--accent-medium)' : 'var(--text-secondary)',
                padding: '12px 20px',
                cursor: 'pointer',
                fontWeight: '600',
                fontSize: '16px',
                transition: 'all 0.2s'
              }}
            >
              📁 Upload Markdown File
            </button>
          </div>

          {activeTab === 'paste' ? (
            <form onSubmit={handleTextSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                <label style={{ fontSize: '15px', fontWeight: '600', color: 'var(--text-secondary)' }}>
                  Paste raw Markdown or AI conversation transcript:
                </label>
                <textarea
                  className="input-field"
                  style={{
                    minHeight: '250px',
                    fontFamily: 'var(--font-code)',
                    fontSize: '14px',
                    lineHeight: '1.6',
                    resize: 'vertical'
                  }}
                  placeholder="Paste your markdown containing code blocks, database discussions, auth flow designs, rate limit specifications..."
                  value={pasteContent}
                  onChange={(e) => setPasteContent(e.target.value)}
                  required
                />
              </div>
              <button
                type="submit"
                className="btn-primary"
                disabled={loading || !pasteContent.trim()}
                style={{ alignSelf: 'flex-end' }}
              >
                {loading ? 'Processing...' : 'Run Cognitive Sync 🚀'}
              </button>
            </form>
          ) : (
            <form onSubmit={handleFileSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '24px' }}>
              <div
                onDragEnter={handleDrag}
                onDragLeave={handleDrag}
                onDragOver={handleDrag}
                onDrop={handleDrop}
                style={{
                  border: dragActive ? '2px dashed var(--accent-medium)' : '2px dashed var(--border-color)',
                  borderRadius: '12px',
                  background: dragActive ? 'rgba(0, 242, 254, 0.02)' : 'rgba(255, 255, 255, 0.01)',
                  padding: '50px 20px',
                  textAlign: 'center',
                  cursor: 'pointer',
                  transition: 'all 0.2s'
                }}
                onClick={() => document.getElementById('file-upload-input')?.click()}
              >
                <input
                  id="file-upload-input"
                  type="file"
                  accept=".md,.txt"
                  onChange={handleFileChange}
                  style={{ display: 'none' }}
                />
                <span style={{ fontSize: '48px', display: 'block', marginBottom: '16px' }}>📄</span>
                {file ? (
                  <div>
                    <p style={{ fontWeight: '600', color: 'var(--accent-medium)', marginBottom: '4px' }}>{file.name}</p>
                    <p style={{ fontSize: '12px', color: 'var(--text-secondary)' }}>{(file.size / 1024).toFixed(2)} KB</p>
                  </div>
                ) : (
                  <div>
                    <p style={{ fontWeight: '600', fontSize: '16px', marginBottom: '8px' }}>
                      Drag and drop your learning file here
                    </p>
                    <p style={{ color: 'var(--text-secondary)', fontSize: '14px' }}>
                      Supports .md, .txt files (Max 5MB) or click to browse
                    </p>
                  </div>
                )}
              </div>

              <button
                type="submit"
                className="btn-primary"
                disabled={loading || !file}
                style={{ alignSelf: 'flex-end' }}
              >
                {loading ? 'Processing...' : 'Upload & Sync 🚀'}
              </button>
            </form>
          )}
        </div>
    </div>
  );
};
