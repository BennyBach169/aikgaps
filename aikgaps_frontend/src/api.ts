import type { Concept } from './components/ConceptCard';

interface RawConcept {
  id: string;
  topic: string;
  priority: 'HIGH' | 'MEDIUM' | 'LOW';
  status?: 'ACTIVE' | 'UNDERSTOOD';
  contextNotes?: string;
  cardData?: Partial<Omit<Concept, 'id' | 'topic' | 'priority' | 'status' | 'understood'>>;
}

const toArray = (value: string[] | undefined): string[] => value ?? [];

const mapConcept = (raw: RawConcept): Concept => ({
  id: raw.id,
  topic: raw.topic,
  priority: raw.priority,
  status: raw.status,
  estimatedMinutes: raw.cardData?.estimatedMinutes,
  whatItIs: raw.cardData?.whatItIs ?? raw.contextNotes ?? 'No description available yet.',
  whyItMattersToThisProject: raw.cardData?.whyItMattersToThisProject ?? '',
  minimumViableUnderstanding: toArray(raw.cardData?.minimumViableUnderstanding),
  architecturalConsequencesIfIgnored: toArray(raw.cardData?.architecturalConsequencesIfIgnored),
  ignoreForNow: toArray(raw.cardData?.ignoreForNow),
  nextConceptsIfYouContinue: toArray(raw.cardData?.nextConceptsIfYouContinue),
  understood: raw.status === 'UNDERSTOOD',
});

export const getConcepts = async (token: string, archived = false): Promise<Concept[]> => {
  const response = await fetch(`/api/concepts${archived ? '/archived' : ''}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!response.ok) throw new Error('Failed to fetch concepts');
  const data: RawConcept[] = await response.json();
  return data.map(mapConcept);
};

export const getConcept = async (conceptId: string, token: string): Promise<Concept> => {
  const response = await fetch(`/api/concepts/${conceptId}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!response.ok) throw new Error('Failed to fetch concept');
  const data: RawConcept = await response.json();
  return mapConcept(data);
};

export const patchConceptUnderstood = async (conceptId: string, token: string) => {
  const response = await fetch(`/api/concepts/${conceptId}/understand`, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${token}`,
    },
    body: JSON.stringify({ understood: true }),
  });
  if (!response.ok) throw new Error('Failed to mark concept as understood');
  return response.json();
};

export const deleteConcept = async (conceptId: string, token: string) => {
  const response = await fetch(`/api/concepts/${conceptId}`, {
    method: 'DELETE',
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!response.ok) throw new Error('Failed to delete concept');
};
