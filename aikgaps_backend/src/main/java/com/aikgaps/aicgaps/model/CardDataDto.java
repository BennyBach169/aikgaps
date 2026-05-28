package com.aikgaps.aicgaps.model;

import java.io.Serializable;
import java.util.List;

public class CardDataDto implements Serializable {
    private int estimatedMinutes;
    private String whatItIs;
    private String whyItMattersToThisProject;
    private List<String> minimumViableUnderstanding;
    private List<String> architecturalConsequencesIfIgnored;
    private List<String> ignoreForNow;
    private List<String> nextConceptsIfYouContinue;

    public CardDataDto() {}

    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }

    public String getWhatItIs() { return whatItIs; }
    public void setWhatItIs(String whatItIs) { this.whatItIs = whatItIs; }

    public String getWhyItMattersToThisProject() { return whyItMattersToThisProject; }
    public void setWhyItMattersToThisProject(String whyItMattersToThisProject) { this.whyItMattersToThisProject = whyItMattersToThisProject; }

    public List<String> getMinimumViableUnderstanding() { return minimumViableUnderstanding; }
    public void setMinimumViableUnderstanding(List<String> minimumViableUnderstanding) { this.minimumViableUnderstanding = minimumViableUnderstanding; }

    public List<String> getArchitecturalConsequencesIfIgnored() { return architecturalConsequencesIfIgnored; }
    public void setArchitecturalConsequencesIfIgnored(List<String> architecturalConsequencesIfIgnored) { this.architecturalConsequencesIfIgnored = architecturalConsequencesIfIgnored; }

    public List<String> getIgnoreForNow() { return ignoreForNow; }
    public void setIgnoreForNow(List<String> ignoreForNow) { this.ignoreForNow = ignoreForNow; }

    public List<String> getNextConceptsIfYouContinue() { return nextConceptsIfYouContinue; }
    public void setNextConceptsIfYouContinue(List<String> nextConceptsIfYouContinue) { this.nextConceptsIfYouContinue = nextConceptsIfYouContinue; }
}
