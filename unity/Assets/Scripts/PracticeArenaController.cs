using System.Collections;
using System.Collections.Generic;
using UnityEngine;

/// <summary>
/// Safe Unity-side demonstration of head tracking, flight and teleport positioning.
/// Attach to the player in your own Unity test scene; assign camera and targets.
/// The Set* methods match the Android menu's settings (see the README for the mapping).
/// </summary>
public sealed class PracticeArenaController : MonoBehaviour
{
    [SerializeField] private Camera playerCamera;
    [SerializeField] private PracticeTarget[] targets;
    [SerializeField] private float sensitivity = 5f;   // Android 0.5 * 10
    [SerializeField] private float flightSpeed = 3f;   // units per second
    [SerializeField] private float shotDelay = 0.5f;   // seconds (Android 500 ms)
    [Header("ESP lines (practice dummies only)")]
    [SerializeField] private Material espLineMaterial; // optional; falls back to Sprites/Default
    [SerializeField] private Color espLineColor = new Color(1f, 0.2f, 0.2f, 1f);
    [SerializeField] private float espLineWidth = 0.02f;
    private bool headDemo, flightDemo, teleportDemo, espDemo;
    private Coroutine runner;
    private readonly Dictionary<PracticeTarget, LineRenderer> espLines =
        new Dictionary<PracticeTarget, LineRenderer>();

    // Feature toggles
    public void SetHeadTrackingDemo(bool enabled) => headDemo = enabled;
    public void SetFlightDemo(bool enabled) { flightDemo = enabled; RefreshRunner(); }
    public void SetTeleportDemo(bool enabled) { teleportDemo = enabled; RefreshRunner(); }
    public void SetEspLinesDemo(bool enabled) { espDemo = enabled; if (!enabled) HideEspLines(); }

    // Settings (same ranges as the Android ConfigManager)
    public void SetSensitivity(float normalized) =>
        sensitivity = Mathf.Clamp(normalized, 0.05f, 1f) * 10f;
    public void SetFlightSpeed(float unitsPerSecond) =>
        flightSpeed = Mathf.Clamp(unitsPerSecond, 0.1f, 10f);
    public void SetShotDelayMs(int milliseconds) =>
        shotDelay = Mathf.Clamp(milliseconds, 50, 2000) / 1000f;

    /// <summary>Re-enables every practice dummy so the demo can be run again.</summary>
    public void ResetTargets()
    {
        if (targets == null) return;
        foreach (var target in targets)
            if (target != null) target.ResetTarget();
    }

    private void Update()
    {
        // Flight moves every frame so its speed does not depend on the shot delay.
        if (flightDemo)
            transform.position += Vector3.up * flightSpeed * Time.deltaTime;

        if (!headDemo || playerCamera == null) return;
        PracticeTarget target = NearestTarget();
        if (target == null) return;
        Vector3 direction = target.HeadAnchor.position - playerCamera.transform.position;
        if (direction.sqrMagnitude > 0.001f)
        {
            Quaternion desired = Quaternion.LookRotation(direction);
            playerCamera.transform.rotation = Quaternion.Slerp(
                playerCamera.transform.rotation, desired,
                Mathf.Clamp01(sensitivity * Time.deltaTime));
        }
    }

    private void LateUpdate()
    {
        if (espDemo) UpdateEspLines();
    }

    /// <summary>
    /// Draws one line from in front of the camera to the head anchor of every live practice
    /// dummy in this scene. It only knows about the targets assigned in the inspector.
    /// </summary>
    private void UpdateEspLines()
    {
        if (targets == null) return;
        Transform cam = playerCamera != null ? playerCamera.transform : transform;
        Vector3 origin = cam.position + cam.forward * 0.5f - cam.up * 0.3f;
        foreach (var candidate in targets)
        {
            if (candidate == null) continue;
            LineRenderer line = GetEspLine(candidate);
            line.enabled = candidate.IsAlive;
            if (!candidate.IsAlive) continue;
            line.SetPosition(0, origin);
            line.SetPosition(1, candidate.HeadAnchor.position);
        }
    }

    private LineRenderer GetEspLine(PracticeTarget target)
    {
        LineRenderer line;
        if (espLines.TryGetValue(target, out line) && line != null) return line;
        var go = new GameObject("PracticeEspLine");
        go.transform.SetParent(transform, false);
        line = go.AddComponent<LineRenderer>();
        line.positionCount = 2;
        line.useWorldSpace = true;
        line.startWidth = espLineWidth;
        line.endWidth = espLineWidth;
        line.material = espLineMaterial != null
            ? espLineMaterial : new Material(Shader.Find("Sprites/Default"));
        line.startColor = espLineColor;
        line.endColor = espLineColor;
        espLines[target] = line;
        return line;
    }

    private void HideEspLines()
    {
        foreach (var line in espLines.Values)
            if (line != null) line.enabled = false;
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
            if (target == null)
            {
                // No live targets right now: keep the demo enabled and check again next frame.
                yield return null;
                continue;
            }

            if (teleportDemo)
            {
                Vector3 behind = target.transform.position - target.transform.forward * 2f;
                transform.position = new Vector3(behind.x, transform.position.y, behind.z);
            }

            // This is a local dummy hit, not a call into any third-party game.
            yield return new WaitForSeconds(Mathf.Max(0.05f, shotDelay));
            if ((flightDemo || teleportDemo) && target != null && target.IsAlive)
                target.SimulateHit();
        }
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
        HideEspLines();
        if (runner != null) StopCoroutine(runner);
        runner = null;
    }
}
