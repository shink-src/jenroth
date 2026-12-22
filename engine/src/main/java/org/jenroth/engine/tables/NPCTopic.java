package org.jenroth.engine.tables;

public class NPCTopic {
    public String pTopic = "";
    public String pText = "";

    public NPCTopic copy() {
        NPCTopic result = new NPCTopic();
        result.pTopic = pTopic;
        result.pText = pText;
        return result;
    }
}
