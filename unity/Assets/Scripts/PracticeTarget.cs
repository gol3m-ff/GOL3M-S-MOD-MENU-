using UnityEngine;

/// <summary>Target dummy used only in the developer-owned Unity practice scene.</summary>
public sealed class PracticeTarget : MonoBehaviour
{
    [SerializeField] private Transform headAnchor;
    public bool IsAlive { get; private set; } = true;
    public Transform HeadAnchor => headAnchor != null ? headAnchor : transform;

    public void SimulateHit()
    {
        if (!IsAlive) return;
        IsAlive = false;
        gameObject.SetActive(false);
    }

    /// <summary>Brings a dummy back so the practice run can be repeated.</summary>
    public void ResetTarget()
    {
        IsAlive = true;
        gameObject.SetActive(true);
    }
}
