package org.jenroth.gui;

import java.util.ArrayDeque;

public class GUIMessageQueue {
    public record GUIMessage(UIMessageType type, int param, int param2) {
        private static final GUIMessage INVALID = new GUIMessage(UIMessageType.UIMSG_Invalid, 0, 0);
    }

    private ArrayDeque<GUIMessage> _currentFrameQueue = new ArrayDeque<>();
    private ArrayDeque<GUIMessage> _nextFrameQueue = new ArrayDeque<>();

    public boolean haveMessages() {
        return !_currentFrameQueue.isEmpty();
    }

    public void clear() {
        _currentFrameQueue.clear();
    }

    public void clearAll() {
        _currentFrameQueue.clear();
        _nextFrameQueue.clear();
    }

    public void swapFrames() {
        ArrayDeque<GUIMessage> tmp = _nextFrameQueue;
        _nextFrameQueue = _currentFrameQueue;
        _currentFrameQueue = tmp;
        assert _nextFrameQueue.isEmpty();
    }

    public void addMessageCurrentFrame(UIMessageType msg) {
        addMessageCurrentFrame(msg, 0, 0);
    }

    public void addMessageCurrentFrame(UIMessageType msg, int param) {
        addMessageCurrentFrame(msg, param, 0);
    }

    public void addMessageCurrentFrame(UIMessageType msg, int param, int param2) {
        _currentFrameQueue.add(new GUIMessage(msg, param, param2));
    }

    public void addMessageNextFrame(UIMessageType msg) {
        addMessageNextFrame(msg, 0, 0);
    }

    public void addMessageNextFrame(UIMessageType msg, int param) {
        addMessageNextFrame(msg, param, 0);
    }

    public void addMessageNextFrame(UIMessageType msg, int param, int param2) {
        _nextFrameQueue.add(new GUIMessage(msg, param, param2));
    }

    /**
     * @return                              The first message of the current frame, which is removed from the queue,
     *                                      or a {@code UIMSG_Invalid} message if there are none.
     */
    public GUIMessage popMessage() {
        GUIMessage result = _currentFrameQueue.poll();
        return result != null ? result : GUIMessage.INVALID;
    }

    public GUIMessage peekMessage() {
        GUIMessage result = _currentFrameQueue.peek();
        return result != null ? result : GUIMessage.INVALID;
    }
}
