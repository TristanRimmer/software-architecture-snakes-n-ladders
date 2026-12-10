**Questions & Answers**  
This document serves as an evaluation of the Snakes & Ladders product in the form of a Q&A  
**Contents**  
This document will attempt to answer the following key questions:  
***1. What Design & Architecture Patterns were used?***  
- Examples of some of the patterns being applied and a detailed example  
***2. How well does the code base conform to SOLID Principles?***  
- What the SOLID principles are, and examples of them in the code base  
- A detailed example of the application of SOLID in the code  
***3. How did parts of the design of the product evolve over time?***  
- How did the package structure evolve throughout development?  
- Were they any major refactors worth mentioning?  
Followed by a final evaluative summary of the project and insights from the module  
**1) What Design & Architecture Pattern were used?s**  
The project makes use of a range of patterns; however, the project was **strategy pattern driven**.  
To list some patterns that were used:  
- **Strategy Pattern**  
- **State Pattern**  
- **Adaptor Pattern**  
- **Observer Pattern**  
- **Command Pattern**  
- **Factory Pattern**  
One example of the strategy pattern was the game rules - `HitCondition` and `WinCondition`  
The strategy pattern can essentially be boiled down to the correct application of interfaces - they were used to outline the methods which would be expected by any particular implementation of itself, whilst trying to encapuslate precisely what an implementation's functionality should be.  
The application of the HitCondition and WinCondition interfaces was an interesting architectural problem to solve.  
The initial implementation I proposed was something along the lines of:  
```  
interface [Rule]Condition:  
   + bool hasPieceFulfilledCondition(Piece)  
   
```  
Whilst this is neatly adhering to the ISP by keeping the interface small, it is pushing its responsibility outside the implementation (or at least the name suggests so). To combat this, I took some time to consider how you could, avoiding if conditions as much as possible in the use of these interface implementations, correctly define methods. What I came up with was:  
```  
interface WinCondition:  
     + WinEvaluationStatus evaluateWinStatus(Piece piece, Board boardProperties)  
   
 interface CollisionCondition:  
     + CollisionStatus evaluateCollisions(Piece piece, GridPosition oldPos, GridPosition proposedPos,  
             List<GridPosition> allCurrentPositions)  
   
```  
The method then returned an enum which was only there to detail what *had* happened in the most implementation-agnostic way possible  
   
 (For example, regardless of the implementation of the Hit Condition, the result would either mean a `MOVEHAPPENED` or a `MOVEDIDNTHAPPEN`. The equivalent for WinCondition is that game should `CONTINUE`, the game is `WON`, or a win was directly prevented by the implementation, therefore being a `CLOSECALL`)  
I believe this was a very good demonstration and application of the strategy pattern. It adheres to SOLID principles expertly by keeping its responsbilities narrow, whilst also ensuring that its inner logic is not exposed to the outside world any more than it has to be. When I implemented this, I wondered if I had made a mistake by passing a Piece into the respective conditions, as there is an argument that this is a coupling of different pieces of logic. However, In order to encapsulate its logic correctly, I felt it was the best solution to have the implementations update the objects themselves rather than propagating this upwards in the chain.  
**2) How well does the code base conform to SOLID Principles?**  
SOLID details a series of principles which - when adhered to - decreases the technical debt of a code base, improves modularity and extendability, and broadly speaking makes the code base easier to work on.  
- **S(ingle responsibility Principle)** - Whilst most classes in the codebase adhere to this rule strictly, a good example in particular is the `PositionTrackingConverter` object.  
- **O(pen-Closed Principle)** - Rule Conditions demonstrate this, but the best example of Open-Closed Principle is the Deserialisers  
- **L(iskov Substitution Principle)** - With how closely tied this rule is to strategy pattern, this appears almost everywhere in the code base.  
- **I(nterface Segregation Principle)** - This is demonstrated primarily through the small and simple interfaces from which the game rules are built off. A particular instance is the GameRule variations.  
- **D(ependency Inversion Principle)** - The idea that high level concepts should not depend on low level implementations is demonstrated well with the `GameRepository` setup, and partially displayed elsewhere, like the infra-usecase-domain structure and the event system.  
One great example of conforming to SOLID principles is the GamePiece & PositionTrackingConverters  
Considering the variety of movement patterns possible, I wanted to be very careful to get the Piece objects right.  
The naive implementation would have the board own the pieces and handle them as logically, the board owns the pieces. However, this is an unecessary coupling and violates SRP. In my implementation, they are separate objects, and they never *really* have to interact with each other.  
In the first draft, I used the strategy pattern on a `Piece` interface and had a `LowerLeftPiece`, `UpperLeftPiece` etc. These then tracked their position using the 2D grid and handled the serpentine movement. This - however - created a coupling between Piece and the spacial position of it on the board which it ultimately didn't need. Instead, the `Piece` had one implementation called `GamePiece`, which stored everything internally as a displacement - the minimum information the piece needs (Ultimately, it doesnt matter to the piece what shape it's path is, it just needs to know how far it has moved).  
   
 It then used a `PositionTrackingConverter` which took on the LowerLeft/UpperRight context to communicate between scalar and vector space.  
What this did for SOLID:  
- `Single Responsibility` - The Piece no longer needed to directly concern itself with the board's. The Piece also does not track its moves internally, this is offloaded onto a subscriber that listens for game events.  
- `Open-Closed`/`Liskov Substitution` - The Piece interface means that the internals can be in whatever format they wish provided it works, and it will still interface with the API. Similarly, If someone wished to make a new `PositionTrackingConverter` that, for example, traversed in column major order, or in a non serpentine movement, they could and it would interface with the rest of the codebase.  
- `Interface Segregation` - The Piece contains methods for getting its position and setting its position. As it stands right now, though, it also contains a getter for the `PositionTrackingConverter`. This is actually a bit of a code smell, as a Piece Implementation shouldn't necessarily *need* one. It was added as an after though when implementing file I/O as my Piece implementation stores as `PositionTrackingConverter` compositionally.  
- `Dependency Inversion` - Building off the previous comment, the compositional architecture I chose for the game piece is not strictly necessary. They do not *have* to depend on each other. However, even in this implementation, at a domain level the PositionTrackingConverter does not know it is owned by a Piece, which is a one-way dependency.  
**3) How did parts of the design of the product evolve over time?**  
The evolution of the products design throughout development can be split into 'Package Structure Changes' and 'Major Logic Refactors'  
**Package Structure Changes**  
The assignment brief specified to follow an 'Infrastructure-Usecase-Domain' package structure. When I began work on this assignment, I didn't *really* understand it. Part of it comes from my software background, being primarily in lower-level languages (C++/Rust) where this paradigm isn't common practise. As a result, initially, everything was just in  
   
 `uk.ac.mmu.game` at a top level. Realistically, this wouldn't have been a problem for *me*, but knowing it would eventually get re-organised, I was lazy with my structure and that slowed down development a lot.  
For example, one major change was the refactoring of the aformentioned `java.util.Random` logic out of my domain. Following this, I then struggled with tackling the problem of text output, and it took me a while to figure out the system I eventually used (Subscriber Interface in Domain, Console Logger in Infrastructure)  
**Major Logic or Architectural Decisions & Refactors**  
There were many smaller refactors and architectural changes throughout the development of the code base, but the most substantial and interesting one was the handling of GameEvents within my code base.  
The GameEvents are handled through an implementation of the Observer pattern, with a Publisher and Subscribers. The Publisher is a domain level concept, received by the turn sequence for dispatching game events, whilst separating the individual subscribers from this logic. One reason for wrapping the subscribers in a container is for single responsbility principle. If instead, I had simply passed a `List<GameEventSubscriber>`, this would provide additional functionality that shouldn't be revealed, like seeing the different subscribers individually, or removing them entirely.  
Additionally, it prevents function signature creep and, by extension, violation of Open/Closed principle.  
In my code base, there are 3 categories of events:  
- Piece Related Events (eg a piece moving, hitting a teleporter)  
- Configurable State Related Events (eg when a hit rule is triggered or win rule prevents a win)  
- Game Related Event Subscribers (eg when a turn changes, when a game is over)  
These are represented by three separate **sealed** interfaces. The EventPublisher could then register subscribers for each type of event individually, which separates concerns. One benefit of this is that a dice roll recorder (which relates to game related events) probably won't care about when a hit rule is triggered, and so the separation prevents that handling requirement.  
Additionally, this wrapper prevents Open/Closed violations. If there wasn't a wrapper, and therefore a list of each type of event subscriber had to be passed individually, if you wanted to have a new event categorisation specific to a particular turn sequence implemetation for example, you would have to modify the turn sequence interface. Instead, this logic is pushed into the wrapper class which ***should*** be handling that responsibility. This prevents changing an interface to meet one implementations specifications, which would be an Open/Closed violation.  
Another reason for this design is for type safety. As mentioned above, the three types of events are **sealed** interfaces. This provides access to exhaustive pattern matching within the subscriber, meaning if new events were added, a compile-time error will be thrown, forcing the subscribers to acknowledge the existance of a new event. The obvious benefit of this is exhaustiveness. A generic subscriber to a type of event would want to know when new implementations have been created.  
One flaw is this design is that, in these pattern matching statements, you can add a `default` flag and eliminate any of that compile-time exhaustiveness. I do not actually believe this is a reasonable counter argument - that is a Java language problem rather than an application issue. However, a more reasonable counter-argument along that line is that there will be many different theoretical subscribers where even these more specific game events are *still* too generic. The aformentioned dice roll recorder would only care about a DiceRoll event and a GameOver event. You can therefore argue that this is a single responsibility principle violation. The obvious solution to that violation is to have every event have individual subscribers, but that raises the problem of system scalability and sensibility:  
- If every event had its own interface, and you had tens/hundreds of events, you'd need tens/hundreds of interfaces. Good for SOLID, but atrocious for system scability.  
- If event event had its own interface, you simply may as well cut out the interface stage and have every event implement a generic 'GameEvent' interface, where subscribers can then simply check if an event is it's desired implementation.  
In summary, the GameEvent handling problem is actually an extremely nuanced architectural problem. I believe my implementation strongly adheres to SOLID principles, primarily ISP, SRP and within reason considering application requirements (such as its small size compared to enterprise software). Moreover, it makes use of more advanced Java programming techniques like method overloading, and exhaustive pattern matching, exploiting the language functionality as much as possible to benefit development (like function reduction and type safety).  
**Final Evaluation**  
**Thoughts**  
The 'Strategy Pattern' driven development has meant that the game logic is easily extensible at a domain level, allowing for a wide range of extensions to be easily implemented. Abstractions like the `GameTurn`, `GameState` are higher level abstractions which help reduce high-level game logic.  
If I were to be critical, the custom Serialise/Deserialise system makes the application, by nature, less pretty. Choosing a custom file type for game saving has required me to make extensive use of `instanceof` which, in any situation at a domain level, would be a serious code smell. As its infrastructure level, its not a problem, but choosing to use other libraries to handle this for me would have reduced my work load, and the volume of code that had to be written.  
Furthermore, if I had more time I would like to eliminate unecessary interfaces where possible. For example, I only have one type of 'PieceContainer' (the locking piece container), and there isn't reason within the scope of this software to need another implementation, meaning the interface is 'overkill'. There are a couple of other instances of this.  
**Module Takeaways & Summary**  
The biggest takeaway from the University Module is this package structure. In a higher level language like Java, it is interesting to see a package structure like this and posed a lot of additional concern at development time. This not only directly demonstrated the benefits for having such a dependency separation, but it also revealed gaps in knowledge that a typical Java developer should have.  
In summary, I would say that this is a *generally* very well written code base. It applies SOLID principles to a high standard, and makes good use of design patterns in a way that **ACTUALLY** benefits developers and improves the development cycle, whilst conforming to the 'Infrastructure-Usecase-Domain' package structure. Any violations of SOLID are minor, and would not require major refactors to resolve these issues, and in a project of this size doesn't really pose as technical debt.  
