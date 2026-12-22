package org.jenroth.engine.evt;

import java.util.ArrayList;
import java.util.List;

class FakeEvtDeps implements EvtDeps {
    // Engine state that the tests set up and read back.
    final EvtProgram localEventMap = new EvtProgram();
    final EvtProgram globalEventMap = new EvtProgram();
    final byte[] mapVars = new byte[75];
    final byte[] decorVars = new byte[125];
    final List<String> statusEvents = new ArrayList<>();
    int nothingHereCount = 0;

    @Override
    public EvtProgram localEventMap() {
        return localEventMap;
    }

    @Override
    public EvtProgram globalEventMap() {
        return globalEventMap;
    }

    @Override
    public String levelString(int index) {
        return "string " + index;
    }

    @Override
    public byte[] mapVars() {
        return mapVars;
    }

    @Override
    public byte[] decorVars() {
        return decorVars;
    }

    @Override
    public void setStatusEvent(String text) {
        statusEvents.add(text);
    }

    @Override
    public void nothingHere() {
        nothingHereCount++;
    }
}
