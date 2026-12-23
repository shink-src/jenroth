package org.jenroth.gui;

import java.util.ArrayDeque;

public class GUIMessageQueue {
    public record GUIMessage(UIMessageType type, int param, int param2) {
        private static final GUIMessage INVALID = new GUIMessage(UIMessageType.UIMSG_Invalid, 0, 0);
    }

    private ArrayDeque<GUIMessage> currentFrameQueue = new ArrayDeque<>();
    private ArrayDeque<GUIMessage> nextFrameQueue = new ArrayDeque<>();

    public boolean haveMessages() {
        return !currentFrameQueue.isEmpty();
    }

    public void clear() {
        currentFrameQueue.clear();
    }

    public void clearAll() {
        currentFrameQueue.clear();
        nextFrameQueue.clear();
    }

    public void swapFrames() {
        ArrayDeque<GUIMessage> tmp = nextFrameQueue;
        nextFrameQueue = currentFrameQueue;
        currentFrameQueue = tmp;
        assert nextFrameQueue.isEmpty();
    }

    public void addMessageCurrentFrame(UIMessageType msg) {
        addMessageCurrentFrame(msg, 0, 0);
    }

    public void addMessageCurrentFrame(UIMessageType msg, int param) {
        addMessageCurrentFrame(msg, param, 0);
    }

    public void addMessageCurrentFrame(UIMessageType msg, int param, int param2) {
        currentFrameQueue.add(new GUIMessage(msg, param, param2));
    }

    public void addMessageNextFrame(UIMessageType msg) {
        addMessageNextFrame(msg, 0, 0);
    }

    public void addMessageNextFrame(UIMessageType msg, int param) {
        addMessageNextFrame(msg, param, 0);
    }

    public void addMessageNextFrame(UIMessageType msg, int param, int param2) {
        nextFrameQueue.add(new GUIMessage(msg, param, param2));
    }

    /**
     * @return                              The first message of the current frame, which is removed from the queue,
     *                                      or a {@code UIMSG_Invalid} message if there are none.
     */
    public GUIMessage popMessage() {
        GUIMessage result = currentFrameQueue.poll();
        return result != null ? result : GUIMessage.INVALID;
    }

    public GUIMessage peekMessage() {
        GUIMessage result = currentFrameQueue.peek();
        return result != null ? result : GUIMessage.INVALID;
    }
}
