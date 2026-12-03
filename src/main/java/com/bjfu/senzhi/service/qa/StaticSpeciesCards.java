package com.bjfu.senzhi.service.qa;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import java.io.InputStream;
import java.util.Map;

/** Names copied from the approved 1de0c3e species seeds, not a live knowledge source. */
@Component
public class StaticSpeciesCards {
    private final Map<String,String> names;
    public StaticSpeciesCards() {
        try(InputStream in=getClass().getResourceAsStream("/qa/m5-species-names.json")) {
            if(in==null)throw new IllegalStateException("Missing approved species names");
            names=new ObjectMapper().readValue(in,new TypeReference<Map<String,String>>(){});
        }catch(Exception e){throw new IllegalStateException("Cannot load static species names",e);}
    }
    public String name(Long id){return id==null?null:names.get(id.toString());}
}
