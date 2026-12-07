package hotelhub.command;

import java.util.*;
import hotelhub.notification.AuditLog;
import hotelhub.exception.UndoNotAllowedException;

public final class CommandHistory {
    private final Deque<Command> undo = new ArrayDeque<>();
    private final Deque<Command> redo = new ArrayDeque<>();
    private final AuditLog audit;
    public CommandHistory(AuditLog audit) { this.audit = audit; }
    public void execute(Command command) {
        try { command.execute(); }
        catch (RuntimeException e) { audit.record("COMMAND FAILED " + command.name() + ": " + e.getMessage()); throw e; }
        undo.push(command); redo.clear(); audit.record("EXECUTE " + command.name());
    }
    public void undo() {
        if (undo.isEmpty()) throw new UndoNotAllowedException("Nothing to undo.");
        Command command = undo.peek();
        try { command.undo(); }
        catch (RuntimeException e) { audit.record("UNDO REFUSED " + command.name() + ": " + e.getMessage()); throw e; }
        undo.pop(); redo.push(command); audit.record("UNDO " + command.name());
    }
    public void redo() {
        if (redo.isEmpty()) throw new UndoNotAllowedException("Nothing to redo.");
        Command command = redo.peek();
        try { command.execute(); }
        catch (RuntimeException e) { audit.record("REDO REFUSED " + command.name() + ": " + e.getMessage()); throw e; }
        redo.pop(); undo.push(command); audit.record("REDO " + command.name());
    }
    public int undoCount() { return undo.size(); }
    public int redoCount() { return redo.size(); }
}
