package local.obsprivacy;

final class SpoutPacing {
    // OBS's older receiver checks name/size/format, not a same-size share
    // handle replacement. Give it several video ticks to see name removal.
    static final long REOPEN_NS=180_000_000L;
    private long epoch=Long.MIN_VALUE, next, resumeAt;
    private int fps;
    private boolean active;
    /** The renderer may continue only after a previous surface is retired at these boundaries. */
    boolean begin(boolean world,long currentEpoch,int rate) {
        boolean revoke=!world||currentEpoch!=epoch;
        if(revoke||fps!=rate) next=0;
        active=world;epoch=currentEpoch;fps=rate;
        return revoke;
    }
    boolean active() { return active; }
    boolean waiting(long now) { return resumeAt!=0 && now-resumeAt<0; }
    void retired(long now) { resumeAt=now+REOPEN_NS; }
    boolean reserve(long now) {
        if(!active || waiting(now) || (next!=0 && now-next<0)) return false;
        next=CaptureBudget.next(now,next,1_000_000_000L / CaptureBudget.fps(fps));
        return true;
    }
}
