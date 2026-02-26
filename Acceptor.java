
public class Acceptor extends PaxosProcess {

    public Acceptor() {
        this.processType = "Acceptor";
    }

    private int promisedId = -1;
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
