package collection;

import model.BloodRequest;
import model.BloodRequestPriorityComparator;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.PriorityQueue;

/**
 * ============================================================================
 * CLASS: RequestListManager
 * SYLLABUS TOPIC: Unit 2 - Collections Framework (LinkedList, PriorityQueue,
 *                          Deque, Iterator)
 * ============================================================================
 *
 * Uses LinkedList<BloodRequest> to maintain blood requests in processing order:
 *   - CRITICAL / HIGH urgency requests are added to the FRONT (addFirst)
 *     so they are prioritized first.
 *   - NORMAL urgency requests are added to the BACK (addLast) in FIFO order.
 * Also provides PriorityQueue<BloodRequest> and Deque<BloodRequest> views.
 */
public class RequestListManager
{
    private final LinkedList<BloodRequest> requestQueue;

    public RequestListManager()
    {
        this.requestQueue = new LinkedList<BloodRequest>();
    }

    public void addRequest(BloodRequest request)
    {
        if (request == null)
        {
            return;
        }
        if (request.isUrgent())
        {
            requestQueue.addFirst(request);
        }
        else
        {
            requestQueue.addLast(request);
        }
    }

    public BloodRequest getNextPendingRequest()
    {
        for (BloodRequest request : requestQueue)
        {
            if ("PENDING".equalsIgnoreCase(request.getStatus()))
            {
                return request;
            }
        }
        return null;
    }

    public BloodRequest findByRequestId(String requestId)
    {
        if (requestId == null)
        {
            return null;
        }
        String target = requestId.trim();
        for (BloodRequest request : requestQueue)
        {
            if (request.getRequestId().equalsIgnoreCase(target))
            {
                return request;
            }
        }
        return null;
    }

    public LinkedList<BloodRequest> getAllRequests()
    {
        return new LinkedList<BloodRequest>(requestQueue);
    }

    /**
     * Builds a PriorityQueue ordered strictly by clinical urgency
     * (CRITICAL > HIGH > NORMAL) using BloodRequestPriorityComparator.
     */
    public PriorityQueue<BloodRequest> getPrioritizedQueue()
    {
        PriorityQueue<BloodRequest> pq = new PriorityQueue<>(new BloodRequestPriorityComparator());
        Iterator<BloodRequest> it = requestQueue.iterator();
        while (it.hasNext())
        {
            pq.offer(it.next());
        }
        return pq;
    }

    /**
     * Returns a Deque view supporting double-ended inspection (peekFirst/peekLast).
     */
    public Deque<BloodRequest> getRequestDeque()
    {
        return new ArrayDeque<>(requestQueue);
    }

    public void clearAll()
    {
        requestQueue.clear();
    }

    public int getTotalRequestCount()
    {
        return requestQueue.size();
    }

    public int getPendingRequestCount()
    {
        int count = 0;
        for (BloodRequest request : requestQueue)
        {
            if ("PENDING".equalsIgnoreCase(request.getStatus()))
            {
                count++;
            }
        }
        return count;
    }
}
