# 090 – Parking Garage with a Semaphore

Many cars want to use a garage with only a few spaces. Every car is its own virtual thread.

## Features

- A fair semaphore controls the entrance
- Drivers give up when they have waited too long
- A blocking queue hands out the space numbers
- A cashier thread handles the payments of all cars
- Compares garages of different sizes

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `ParkingGarageApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out ParkingGarageApp
```

## Example

```
Car 7 parks on space 2 (0 free, 1 waiting)
Car 9 gives up after 118 ms
Car 7 leaves space 2
```

## What I Learned

- Limiting access with `Semaphore` and `tryAcquire`
- Producer and consumer with a `BlockingQueue`
- Stopping a consumer with a special last element
- Why the order of two operations matters when threads are involved
