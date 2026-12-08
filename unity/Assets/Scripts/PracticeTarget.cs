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
}
