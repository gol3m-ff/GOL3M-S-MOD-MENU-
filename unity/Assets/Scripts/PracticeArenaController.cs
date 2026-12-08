using System.Collections;
using UnityEngine;

/// <summary>
/// Safe Unity-side demonstration of head tracking, flight and teleport positioning.
/// Attach to the player in your own Unity test scene; assign camera and targets.
/// </summary>
public sealed class PracticeArenaController : MonoBehaviour
{
    [SerializeField] private Camera playerCamera;
    [SerializeField] private PracticeTarget[] targets;
    [SerializeField] private float sensitivity = 5f;
    [SerializeField] private float flightSpeed = 3f;
    [SerializeField] private float shotDelay = 0.5f;
    private bool headDemo, flightDemo, teleportDemo;
    private Coroutine runner;

    public void SetHeadTrackingDemo(bool enabled) => headDemo = enabled;
    public void SetFlightDemo(bool enabled) { flightDemo = enabled; RefreshRunner(); }
    public void SetTeleportDemo(bool enabled) { teleportDemo = enabled; RefreshRunner(); }

    private void Update()
    {
        if (!headDemo || playerCamera == null) return;
        PracticeTarget target = NearestTarget();
        if (target == null) return;
        Vector3 direction = target.HeadAnchor.position - playerCamera.transform.position;
        if (direction.sqrMagnitude > 0.001f)
        {
            Quaternion desired = Quaternion.LookRotation(direction);
            playerCamera.transform.rotation = Quaternion.Slerp(
                playerCamera.transform.rotation, desired, sensitivity * Time.deltaTime);
        }
    }

    private void RefreshRunner()
    {
        if (runner != null) StopCoroutine(runner);
        runner = (flightDemo || teleportDemo) ? StartCoroutine(DemoLoop()) : null;
    }

    private IEnumerator DemoLoop()
    {
        while (flightDemo || teleportDemo)
        {
            PracticeTarget target = NearestTarget();
            if (target == null) break;

            if (flightDemo)
                transform.position += Vector3.up * flightSpeed * Time.deltaTime;

            if (teleportDemo)
            {
                Vector3 behind = target.transform.position - target.transform.forward * 2f;
                transform.position = new Vector3(behind.x, transform.position.y, behind.z);
            }

            // This is a local dummy hit, not a call into any third-party game.
            yield return new WaitForSeconds(Mathf.Max(0.05f, shotDelay));
            if (target != null && target.IsAlive) target.SimulateHit();
        }
        flightDemo = false;
        teleportDemo = false;
        runner = null;
    }

    private PracticeTarget NearestTarget()
    {
        PracticeTarget best = null;
        float bestDistance = float.MaxValue;
        if (targets == null) return null;
        foreach (var candidate in targets)
        {
            if (candidate == null || !candidate.IsAlive) continue;
            float d = Vector3.Distance(transform.position, candidate.transform.position);
            if (d < bestDistance) { bestDistance = d; best = candidate; }
        }
        return best;
    }

    private void OnDisable()
    {
        if (runner != null) StopCoroutine(runner);
        runner = null;
    }
}
