package com.bjfu.senzhi.dto;

/** Display-only source context; IDs are validated again in the create transaction. */
public class ExpertQuestionPrefill {
    private final String sourceType, title, background, speciesName;
    private final Long sourceId, speciesId, fileId;
    public ExpertQuestionPrefill(String sourceType, Long sourceId, Long speciesId, Long fileId,
            String title, String background, String speciesName) {
        this.sourceType=sourceType; this.sourceId=sourceId; this.speciesId=speciesId; this.fileId=fileId;
        this.title=title; this.background=background; this.speciesName=speciesName;
    }
    public String getSourceType(){return sourceType;}
    public Long getSourceId(){return sourceId;}
    public Long getSpeciesId(){return speciesId;}
    public Long getFileId(){return fileId;}
    public String getTitle(){return title;}
    public String getBackground(){return background;}
    public String getSpeciesName(){return speciesName;}
}
