
import java.util.List;

public class Proposer extends PaxosProcess {

    private String proposal;
    private final int ballotId;
    private final List<Acceptor> acceptors;

    private enum Phase { INIT, PREPARE, ACCEPT, DONE }
    private Phase phase = Phase.INIT;

    private final int majority;

    private java.util.Set<Integer> prepareAcks = new java.util.HashSet<>();
    private java.util.Set<Integer> acceptAcks = new java.util.HashSet<>();

    private int highestAcceptedId = -1;
    private String highestAcceptedValue = null;
    private String valueToPropose = null;

    Proposer(List<Acceptor> acceptors, String proposal, int ballotId) {
        this.processType = "Proposer";
        this.acceptors = acceptors;
        this.proposal = proposal;
        this.ballotId = ballotId;
        this.majority = (acceptors.size() / 2) + 1;
    }

    @Override
    public boolean nextTask() {
        Message msg = MessagePool.receive(this.getProcessId());
        if (msg != null) {
            this.log(msg);
            Message.MessageType messageType = msg.getMessageType();
            switch (messageType) {
                case acknowledge: {
                    int from = msg.getFrom();
                    int n = msg.getBallotId();
                    String enc = msg.getConsensusValue(); // could be "REJECT" or "<id>:<value>"
                    
                    // Only process prepare-phase acks for our ballot
                    if (phase == Phase.PREPARE && n == ballotId) {
                        if (prepareAcks.add(from)) {
                            // If acceptor tells us it previously accepted something, track the highest
                            if (enc != null && !"REJECT".equals(enc)) {
                                int idx = enc.indexOf(':');
                                if (idx >= 0) {
                                    try {
                                        int aid = Integer.parseInt(enc.substring(0, idx));
                                        String aval = enc.substring(idx + 1);
                                        if (aid > highestAcceptedId && aval != null && !aval.isEmpty()) {
                                            highestAcceptedId = aid;
                                            highestAcceptedValue = aval;
                                        }
                                    } catch (NumberFormatException ignored) {}
                                }
                            }
                        }

                        if (prepareAcks.size() == acceptors.size() && valueToPropose == null) {
                            valueToPropose = (highestAcceptedId >= 0) ? highestAcceptedValue : proposal;

                            log("received all prepare acks; proposing value <" + valueToPropose + "> with ballot " + ballotId);

                            for (Acceptor a : acceptors) {
                                MessagePool.send(new Message(this.getProcessId(), a.getProcessId(), Message.MessageType.accept, ballotId, valueToPropose));
                            }
                            phase = Phase.ACCEPT;
                        }
                    }
                    // If we're in accept phase, count only *successful* accept acks
                    if (phase == Phase.ACCEPT && n == ballotId) {
                        String cv = msg.getConsensusValue();

                        // In accept phase, only count acknowledgements from successful accept requests.
                        // These have consensusValue == null.
                        // Prepare acks and rejects carry a payload and must not be counted.
                        if (cv == null) {
                            acceptAcks.add(from);

                            if (acceptAcks.size() >= majority) {
                                log("accept majority for ballot " + ballotId + " (value <" + valueToPropose + ">)");
                                phase = Phase.DONE;
                            }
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
            // no message received; send a single message as appropriate to proposer progress
            if (phase == Phase.INIT) {
                for (Acceptor a : acceptors) {
                    MessagePool.send(new Message(this.getProcessId(), a.getProcessId(), Message.MessageType.prepare, ballotId));
                }
                log("sent prepare " + ballotId + " to " + acceptors.size() + " acceptors");
                phase = Phase.PREPARE;
            }
        }
        return phase == Phase.DONE; 

    }
}
