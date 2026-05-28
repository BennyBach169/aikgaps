import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/useAuth';

interface JobResponse {
  jobId: string;
  status: 'RECEIVED' | 'PROCESSING' | 'CLASSIFIED' | 'ENRICHING' | 'DONE' | 'FAILED';
  totalConcepts: number;
  processedConcepts: number;
  rejectionReason: string;
}

export const ProcessingStatus: React.FC = () => {
  const { jobId } = useParams<{ jobId: string }>();
  const navigate = useNavigate();
  const { token, logout } = useAuth();
  
  const [job, setJob] = useState<JobResponse | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!jobId || !token) return;

    let timeoutId: ReturnType<typeof setTimeout> | undefined;

    const pollJob = async () => {
      try {
        const response = await fetch(`/api/jobs/${jobId}`, {
          headers: { 'Authorization': `Bearer ${token}` }
        });

        if (!response.ok) {
          const message = await response.text();
          if (response.status === 401) {
            logout();
            navigate('/login', { replace: true });
            return;
          }
          if (response.status === 403) {
            throw new Error(message || 'You do not have access to this job. Sign in with the account that created it.');
          }
          if (response.status === 404) {
            throw new Error('This processing job was not found. It may have been deleted or never created.');
          }
          throw new Error(message || 'Failed to fetch job status');
        }

        const data: JobResponse = await response.json();
        setJob(data);

        if (data.status === 'DONE') {
          timeoutId = setTimeout(() => {
            navigate(`/dashboard/${data.jobId}`);
          }, 1500);
        } else if (data.status === 'FAILED') {
          // Halt polling on failure
        } else {
          timeoutId = setTimeout(pollJob, 2000);
        }
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Error communicating with backend');
      }
    };

    pollJob();

    return () => {
      if (timeoutId) clearTimeout(timeoutId);
    };
  }, [jobId, token, logout, navigate]);

  if (error) {
    return (
      <div style={{ maxWidth: '600px', margin: '80px auto', padding: '0 20px' }}>
          <div className="glass-panel" style={{ padding: '30px', border: '1px solid var(--accent-high)', textAlign: 'center' }}>
            <span style={{ fontSize: '48px', display: 'block', marginBottom: '16px' }}>⚠️</span>
            <h2 style={{ color: 'var(--accent-high)', marginBottom: '12px' }}>Connection Error</h2>
            <p style={{ color: 'var(--text-secondary)' }}>{error}</p>
            <button onClick={() => window.location.reload()} className="btn-primary" style={{ marginTop: '20px' }}>
              Retry Connection
            </button>
          </div>
      </div>
    );
  }

  // Calculate percentage
  let percentage = 0;
  let statusText = 'Initializing Job...';

  if (job) {
    if (job.status === 'RECEIVED') {
      percentage = 10;
      statusText = 'Sync request received. Queued in processing database.';
    } else if (job.status === 'PROCESSING') {
      percentage = 25;
      statusText = 'Stage 1: Scanning markdown for architectural concepts...';
    } else if (job.status === 'CLASSIFIED') {
      percentage = 40;
      statusText = `Stage 1 Complete: Extracted ${job.totalConcepts} concepts. Preparing Stage 2 enrichment...`;
    } else if (job.status === 'ENRICHING') {
      const enrichmentProgress = job.totalConcepts > 0 ? (job.processedConcepts / job.totalConcepts) * 55 : 0;
      percentage = Math.floor(40 + enrichmentProgress);
      statusText = `Stage 2: Enriching concept '${job.processedConcepts + 1}' of ${job.totalConcepts} (free tier API rate spacing)...`;
    } else if (job.status === 'DONE') {
      percentage = 100;
      statusText = 'Sync complete! Aligning dashboard...';
    } else if (job.status === 'FAILED') {
      percentage = 100;
      statusText = 'Processing halted due to failure.';
    }
  }

  return (
    <div style={{ maxWidth: '600px', margin: '80px auto', padding: '0 20px' }}>
        <div className="glass-panel" style={{ padding: '40px', textAlign: 'center' }}>
          
          {job?.status === 'FAILED' ? (
            <div>
              <span style={{ fontSize: '56px', display: 'block', marginBottom: '20px' }}>❌</span>
              <h2 style={{ fontSize: '28px', color: 'var(--accent-high)', marginBottom: '16px' }}>Sync Job Failed</h2>
              
              <div style={{
                background: 'rgba(2, 4, 8, 0.5)',
                border: '1px solid var(--border-color)',
                borderRadius: '8px',
                padding: '20px',
                marginBottom: '24px',
                textAlign: 'left',
                fontFamily: 'var(--font-code)',
                fontSize: '14px',
                color: 'var(--text-primary)',
                lineHeight: '1.6'
              }}>
                <strong>Rejection Reason:</strong>
                <p style={{ marginTop: '8px', color: 'var(--accent-high)' }}>
                  {job.rejectionReason || 'No technical or architectural developer concepts detected in the uploaded text.'}
                </p>
              </div>

              <button onClick={() => navigate('/upload')} className="btn-secondary">
                Go Back to Upload
              </button>
            </div>
          ) : (
            <div>
              <div style={{ display: 'flex', justifyContent: 'center', marginBottom: '24px' }}>
                <div className="spinner" />
                <style>{`
                  .spinner {
                    position: relative;
                    width: 80px;
                    height: 80px;
                    border-radius: 50%;
                    border: 3px solid rgba(0, 242, 254, 0.1);
                    border-top-color: var(--accent-medium);
                    animation: spin 1s infinite linear;
                  }
                  @keyframes spin {
                    0% { transform: rotate(0deg); }
                    100% { transform: rotate(360deg); }
                  }
                `}</style>
              </div>

              <h2 style={{ fontSize: '28px', fontWeight: '800', marginBottom: '16px' }}>Cognitive Synchronization</h2>
              <p style={{ color: 'var(--text-secondary)', marginBottom: '32px', minHeight: '48px', fontSize: '15px' }}>
                {statusText}
              </p>

              {/* Progress Bar Container */}
              <div style={{
                width: '100%',
                background: 'rgba(255, 255, 255, 0.05)',
                border: '1px solid var(--border-color)',
                height: '16px',
                borderRadius: '8px',
                overflow: 'hidden',
                position: 'relative',
                boxShadow: '0 0 10px rgba(0, 0, 0, 0.5)'
              }}>
                <div style={{
                  width: `${percentage}%`,
                  height: '100%',
                  background: 'linear-gradient(90deg, var(--accent-medium) 0%, var(--accent-low) 100%)',
                  boxShadow: '0 0 10px var(--accent-medium)',
                  borderRadius: '8px',
                  transition: 'width 0.4s ease'
                }} />
              </div>

              <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: '10px', fontSize: '13px', color: 'var(--text-secondary)' }}>
                <span>Progress</span>
                <span>{percentage}%</span>
              </div>
            </div>
          )}

        </div>
    </div>
  );
};
