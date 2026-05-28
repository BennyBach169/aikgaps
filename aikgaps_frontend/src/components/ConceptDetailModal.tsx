import React from 'react';
import { patchConceptUnderstood } from '../api';
import { useAuth } from '../context/useAuth';
import type { Concept } from './ConceptCard';

interface Props {
  concept: Concept | null;
  onClose: () => void;
  onMarked: (id: string) => void;
}

export const ConceptDetailModal: React.FC<Props> = ({ concept, onClose, onMarked }) => {
  const { token } = useAuth();
  const [loading, setLoading] = React.useState(false);

  if (!concept) return null;

  const handleUnderstood = async () => {
    if (!token) return;
    setLoading(true);
    try {
      await patchConceptUnderstood(concept.id, token);
      onMarked(concept.id);
      onClose();
    } catch (e) {
      console.error(e);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-content" onClick={e => e.stopPropagation()}>
        <h2>{concept.topic}</h2>
        {concept.estimatedMinutes ? <p><strong>Estimated time:</strong> {concept.estimatedMinutes} minutes</p> : null}
        <p><strong>What it is:</strong> {concept.whatItIs}</p>
        <p><strong>Why it matters:</strong> {concept.whyItMattersToThisProject}</p>
        <p><strong>Minimum Viable Understanding:</strong></p>
        <ul>
          {concept.minimumViableUnderstanding.map((i, idx) => (
            <li key={idx}>{i}</li>
          ))}
        </ul>
        <p><strong>Consequences if ignored:</strong></p>
        <ul>
          {concept.architecturalConsequencesIfIgnored.map((i, idx) => (
            <li key={idx}>{i}</li>
          ))}
        </ul>
        <p><strong>Ignore for now:</strong></p>
        <ul>
          {concept.ignoreForNow.map((i, idx) => (
            <li key={idx}>{i}</li>
          ))}
        </ul>
        <p><strong>Next concepts:</strong></p>
        <ul>
          {concept.nextConceptsIfYouContinue.map((i, idx) => (
            <li key={idx}>{i}</li>
          ))}
        </ul>
        <button className="btn-primary" onClick={handleUnderstood} disabled={loading}>
          {loading ? 'Saving...' : 'Mark as Understood'}
        </button>
        <button className="btn-secondary" onClick={onClose} style={{ marginLeft: '12px' }}>
          Close
        </button>
      </div>
    </div>
  );
};
