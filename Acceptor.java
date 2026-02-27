
/**
 * Acceptor implements the acceptor role in Paxos.
 *
 * It maintains:
 *   - promisedId: highest ballot ID promised not to accept lower ballots.
 *   - acceptedId: ballot ID of the last accepted proposal.
 *   - acceptedValue: value of the last accepted proposal.
 *
 * It responds to:
 *   - prepare: promises if ballot is higher than any previously promised.
 *   - accept: accepts proposal if ballot is >= promisedId.
 *   - learn: returns the last accepted value (if any).
 */

public class Acceptor extends PaxosProcess {

    public Acceptor() {
        this.processType = "Acceptor";
    }
    // Highest ballot ID this acceptor has promised not to contradict.
    private int promisedId = -1;
    // Ballot ID and value of the last accepted proposal
    private int acceptedId = -1;
    private String acceptedValue = null;

    @Override
    public boolean nextTask() {
        Message msg = MessagePool.receive(this.getProcessId());
        if (msg != null) {
            this.log(msg);
            Message.MessageType messageType = msg.getMessageType();
            switch (messageType) {
                case prepare: {
                    int n = msg.getBallotId();
                    
                    // Acceptor will not accept proposals with ballot IDs lower than n.
                    if(n > promisedId) {
                        promisedId = n;
                        String prior = acceptedId + ":" + (acceptedValue == null ? "null" : acceptedValue);

                        MessagePool.send(new Message(this.getProcessId(), msg.getFrom(), Message.MessageType.acknowledge, n, prior));
                        log("ballot id " + n + " promised");
                    } else {
                        MessagePool.send(new Message(this.getProcessId(), msg.getFrom(), Message.MessageType.acknowledge, promisedId, "REJECT"));
                        log("ballot id " + n + " declined (promised " + promisedId + ")");
                    }
                }
                break;
                case accept: {
                    int n = msg.getBallotId();
                    String v = msg.getConsensusValue();
                    
                    // Acceptor will accept the proposal if its ballot ID is at least as high as any it has promised.
                    if (n >= promisedId) {
                        promisedId = n;
                        acceptedId = n;
                        acceptedValue = v;
                        
                        MessagePool.send(new Message(this.getProcessId(), msg.getFrom(), Message.MessageType.acknowledge, n));
                        log("accepted " + n + ":" + v);
                    } else {
                        MessagePool.send(new Message(this.getProcessId(), msg.getFrom(), Message.MessageType.acknowledge, promisedId, "REJECT"));
                        log("accept request for " + n + " declined (promised " + promisedId + ")");
                    }
                }
                break;
                case learn: {
                    if(acceptedId >= 0 && acceptedValue != null) {
                        MessagePool.send(new Message(this.getProcessId(), msg.getFrom(), Message.MessageType.value,acceptedId, acceptedValue));
                    } else {
                        MessagePool.send(new Message(this.getProcessId(), msg.getFrom(), Message.MessageType.value, -1, null));
                    }
                }
                break;
                
                default: {
                    log("incorrect message <" + msg.getMessageType() + "> received");
                    return true;
                }
            }

        } else {
            // acceptor only sends messages in response to one received
        }

        return false;
    }
}
