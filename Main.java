
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class    Main {
    private static final Random rand = new Random();

    public static void main(String[] args) throws Exception {

        int noOfAcceptors = 3;
        int noOfProposers = 3;
        // int noOf Proposers = 1; // used for Appendix A, single proposer test
        int noOfLearners = 2;
        //int maxProcessSteps = 400; // used for Appendix D, unreliable network test
        int maxProcessSteps = 200;

        List<Acceptor> acceptors = new ArrayList<>();
        for (int i = 0; i < noOfAcceptors; i++) {
            acceptors.add(new Acceptor());
        }

        String[] proposals = {"first", "second", "third", "fourth", "fifth"};

        List<Proposer> proposers = new ArrayList<>();
        for (int i = 0; i < noOfProposers; i++) {
            // proposers.add(new Proposer(scramble(acceptors), proposals[i], 1000 + (i * 100))); // used for Appendix C, used to show adoption of previously accepted value.
            proposers.add(new Proposer(scramble(acceptors), proposals[i], 1000 + i)); 
        }

        List<Learner> learners = new ArrayList<>();
        for (int i = 0; i < noOfLearners; i++) {
            learners.add(new Learner(scramble(acceptors)));
        }

        List<PaxosProcess> paxosProcesses = new ArrayList<>();
        paxosProcesses.addAll(proposers);
        paxosProcesses.addAll(acceptors);
        paxosProcesses.addAll(learners);

        ParallelRunner ps = new ParallelRunner();
        ps.runProcessesInParallel(paxosProcesses, maxProcessSteps,500,1500);

        // runProcessesInParallel doesn't return until the prescribed number of steps has been executed, so PaxosProcesses can be inspected here if desirable
        System.out.println("done");
    }

    private static <T> List<T> scramble(List<T> list) {
        List<T> copy = new ArrayList<>(list);
        List<T> res = new ArrayList<>();
        while (!copy.isEmpty()) {
            res.add(copy.remove(rand.nextInt(copy.size())));
        }
        return res;
    }
}