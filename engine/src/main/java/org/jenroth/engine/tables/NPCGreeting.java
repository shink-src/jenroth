package org.jenroth.engine.tables;

public class NPCGreeting {
    public String pGreeting1 = ""; // at first meet
    public String pGreeting2 = ""; // at latest meets

    public NPCGreeting copy() {
        NPCGreeting result = new NPCGreeting();
        result.pGreeting1 = pGreeting1;
        result.pGreeting2 = pGreeting2;
        return result;
    }
}
