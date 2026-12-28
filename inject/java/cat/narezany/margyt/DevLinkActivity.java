package cat.narezany.margyt;

// Legacy pairing is disabled and the activity is no longer exported.
public final class DevLinkActivity extends android.app.Activity {
    @Override protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        setResult(RESULT_CANCELED);
        finish();
    }
}
