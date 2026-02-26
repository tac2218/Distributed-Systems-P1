
import java.util.List;

public class Learner extends PaxosProcess {

    private final List<Acceptor> acceptors;

    private final int majority;
    private int pollIndex = 0;

    private java.util.Map<Integer, String> acceptedByAcceptor = new java.util.HashMap<>();
    private String learnedValue = null;

    public Learner(List<Acceptor> acceptors) {
        this.processType = "Learner";
        this.acceptors = acceptors;
        this.majority = (acceptors.size() / 2) + 1;
    }

    @Override
    public boolean nextTask() {
        Message msg = MessagePool.receive(this.getProcessId());
        if (msg != null) {
            this.log(msg);
            Message.MessageType messageType = msg.getMessageType();
            switch (messageType) {
                case value: {
                    int from = msg.getFrom();
                    int ballot = msg.getBallotId();
                    String v = msg.getConsensusValue();

                    if (ballot < 0 || v == null) {
                        break; // acceptor hasn't accepted anything
                    }

                    acceptedByAcceptor.put(from, ballot + ":" + v);
                    log("learned " + ballot + ":" + v);

                    // Count identical values
                    java.util.Map<String, Integer> counts = new java.util.HashMap<>();

                    for (String enc : acceptedByAcceptor.values()) {
                        int idx = enc.indexOf(':');
                        if (idx < 0) continue;
                        String val = enc.substring(idx + 1);

                        counts.put(val, counts.getOrDefault(val, 0) + 1);
                    }

                    for (java.util.Map.Entry<String, Integer> e : counts.entrySet()) {
                        if (e.getValue() >= majority) {
                            learnedValue = e.getKey();
                            log("*** Consensus! value is <" + learnedValue + "> ***");
                            break;
                        }
                    }
                }
                break;

                default: {
                    log("incorrect message <" + msg.getMessageType() + "> received");
                    return true;
                }
            }
        } else {
             // Poll acceptors one at a time
            if (!acceptors.isEmpty() && learnedValue == null) {
                Acceptor a = acceptors.get(pollIndex % acceptors.size());
                pollIndex++;
                MessagePool.send(new Message(
                        this.getProcessId(),
                        a.getProcessId(),
                        Message.MessageType.learn
                ));
            }
        }
        return learnedValue != null;
    }
}
