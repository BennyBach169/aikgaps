import React, { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { getConcepts } from '../api';
import { useAuth } from '../context/useAuth';
import { ConceptCard } from '../components/ConceptCard';
import type { Concept } from '../components/ConceptCard';
import { FilterToggle } from '../components/FilterToggle';

interface Props {
  archived?: boolean;
}

export const CardsDashboard: React.FC<Props> = ({ archived = false }) => {
  const { token } = useAuth();
  const navigate = useNavigate();
  const [concepts, setConcepts] = useState<Concept[]>([]);
  const [selectedPriorities, setSelectedPriorities] = useState<Array<'HIGH' | 'MEDIUM' | 'LOW'>>([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  // Fetch concepts (polling every 2 seconds)
  useEffect(() => {
    if (!token) return;
    let cancelled = false;
    const fetchData = async () => {
      try {
        const data = await getConcepts(token, archived);
        if (!cancelled) {
          setConcepts(data);
          setError('');
        }
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Failed to load concepts');
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    };
    fetchData();
    const interval = setInterval(fetchData, 2000);
    return () => {
      cancelled = true;
      clearInterval(interval);
    };
  }, [token, archived]);

  const handleView = useCallback((concept: Concept) => {
    navigate(`/concepts/${concept.id}`);
  }, [navigate]);

  const filtered = selectedPriorities.length === 0
    ? concepts
    : concepts.filter(c => selectedPriorities.includes(c.priority));

  return (
    <div className="glass-panel" style={{ padding: '30px', maxWidth: '1200px', margin: '80px auto' }}>
      <h2 style={{ color: 'var(--accent-medium)', marginBottom: '24px' }}>
        {archived ? 'Archived Gaps' : 'Concept Dashboard'}
      </h2>
      <FilterToggle selected={selectedPriorities} onChange={setSelectedPriorities} />
      {error && <p style={{ color: 'var(--accent-high)', marginTop: '16px' }}>{error}</p>}
      {loading && <p style={{ color: 'var(--text-secondary)', marginTop: '16px' }}>Loading concepts...</p>}
      <div className="cards-grid" style={{ display: 'grid', gap: '24px', marginTop: '24px', gridTemplateColumns: 'repeat(auto-fill, minmax(260px, 1fr))' }}>
        {filtered.map(concept => (
          <ConceptCard key={concept.id} concept={concept} onView={handleView} />
        ))}
      </div>
      {!loading && !error && filtered.length === 0 && (
        <p style={{ color: 'var(--text-secondary)', marginTop: '24px' }}>
          {archived ? 'No archived concepts yet.' : 'No active concepts yet. Upload a session to start syncing.'}
        </p>
      )}
    </div>
  );
};
